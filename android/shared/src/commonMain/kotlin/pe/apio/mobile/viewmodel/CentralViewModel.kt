package pe.apio.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pe.apio.mobile.datos.SesionStore
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.red.DespachoApi
import pe.apio.mobile.red.DespachoApiException

// Roles de apio-microservicios que pueden crear y cancelar emergencias.
private val ROLES_CENTRAL = setOf("DESPACHADOR", "ADMIN")

data class CentralUiState(
    val sesion: SesionDespacho? = null,
    /** Todas las emergencias, la mas nueva primero. */
    val emergencias: List<EmergenciaDto> = emptyList(),
    val ambulancias: List<AmbulanciaDto> = emptyList(),
    val cargando: Boolean = false,
    val mensaje: String? = null,
    /** Aviso del resultado de la ultima accion. */
    val aviso: String? = null,
)

/**
 * ViewModel del modo despacho (central de emergencias): inicia sesion en el
 * gateway como despachador, consulta emergencias y ambulancias cada 10 s,
 * crea emergencias y las cancela. [api] es null en el @Preview.
 */
class CentralViewModel(
    private val api: DespachoApi?,
    private val sesiones: SesionStore? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CentralUiState())
    val uiState: StateFlow<CentralUiState> = _uiState.asStateFlow()

    private var sondeoJob: Job? = null

    init {
        sesiones?.leer()?.takeIf { it.rol in ROLES_CENTRAL && api != null }?.let { guardada ->
            _uiState.update { it.copy(sesion = guardada) }
            iniciarSondeo()
        }
    }

    fun iniciarSesion(email: String, password: String) =
        entrar(mensaje401 = "Correo o contrasena incorrectos") { it.login(email.trim(), password) }

    /** Ver [DespachoViewModel.iniciarSesionGoogle]. */
    fun iniciarSesionGoogle(idToken: String) = entrar(mensaje401 = null) { it.loginGoogle(idToken) }

    fun mostrarError(mensaje: String) {
        _uiState.update { it.copy(cargando = false, mensaje = mensaje) }
    }

    private fun entrar(mensaje401: String?, pedirSesion: suspend (DespachoApi) -> SesionDespacho) {
        val servicio = api ?: return
        if (_uiState.value.cargando) return
        _uiState.update { it.copy(cargando = true, mensaje = null) }
        viewModelScope.launch {
            try {
                val sesion = pedirSesion(servicio)
                if (sesion.rol !in ROLES_CENTRAL) {
                    _uiState.update {
                        it.copy(cargando = false, mensaje = "Esta pantalla es para despachadores (tu rol es ${sesion.rol})")
                    }
                    return@launch
                }
                sesiones?.guardar(sesion)
                _uiState.update { it.copy(sesion = sesion, cargando = false) }
                iniciarSondeo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                val texto = if (e.codigo == 401 && mensaje401 != null) mensaje401 else e.message
                _uiState.update { it.copy(cargando = false, mensaje = texto) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, mensaje = "No se pudo conectar con el servidor") }
            }
        }
    }

    fun cerrarSesion(mensaje: String? = null) {
        sondeoJob?.cancel()
        sondeoJob = null
        if (_uiState.value.sesion != null) sesiones?.borrar()
        _uiState.value = CentralUiState(mensaje = mensaje)
    }

    fun refrescar() {
        viewModelScope.launch { consultar() }
    }

    fun crearEmergencia(latitud: Double, longitud: Double, descripcion: String) = ejecutar { servicio, token ->
        val creada = servicio.crearEmergencia(token, latitud, longitud, descripcion.trim())
        // el backend la deja REGISTRADA si no hay ambulancia o falla el ruteo
        if (creada.estado == "ASIGNADA") "Emergencia #${creada.id} asignada"
        else "Emergencia #${creada.id} registrada sin ambulancia. ${creada.observacion.orEmpty()}".trim()
    }

    fun cancelarEmergencia(id: Long) = ejecutar { servicio, token ->
        servicio.cambiarEstado(token, id, "CANCELADA")
        "Emergencia #$id cancelada"
    }

    /** Corre una accion que devuelve el aviso a mostrar y despues refresca. */
    private fun ejecutar(accion: suspend (DespachoApi, String) -> String) {
        val servicio = api ?: return
        val sesion = _uiState.value.sesion ?: return
        // evita crear dos veces la misma emergencia por un doble toque
        if (_uiState.value.cargando) return
        _uiState.update { it.copy(cargando = true, mensaje = null, aviso = null) }
        viewModelScope.launch {
            try {
                val aviso = accion(servicio, sesion.token)
                _uiState.update { it.copy(cargando = false, aviso = aviso) }
                consultar()
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                if (e.codigo == 401) cerrarSesion("Tu sesión expiró, inicia sesión otra vez")
                else _uiState.update { it.copy(cargando = false, mensaje = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, mensaje = "No se pudo completar la operacion") }
            }
        }
    }

    private fun iniciarSondeo() {
        sondeoJob?.cancel()
        sondeoJob = viewModelScope.launch {
            while (isActive) {
                consultar()
                delay(SONDEO_DESPACHO_MS)
            }
        }
    }

    private suspend fun consultar() {
        val servicio = api ?: return
        val sesion = _uiState.value.sesion ?: return
        try {
            val emergencias = servicio.emergencias(sesion.token).sortedByDescending { it.id }
            val ambulancias = servicio.ambulancias(sesion.token).sortedBy { it.placa }
            // si se cerro sesion mientras llegaba la respuesta, se descarta
            _uiState.update {
                if (it.sesion == null) it else it.copy(emergencias = emergencias, ambulancias = ambulancias)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DespachoApiException) {
            if (e.codigo == 401) cerrarSesion("Tu sesión expiró, inicia sesión otra vez")
        } catch (_: Exception) {
            // sin red: queda lo ultimo que se sabia y el sondeo reintenta
        }
    }

    override fun onCleared() {
        api?.cerrar()
    }
}
