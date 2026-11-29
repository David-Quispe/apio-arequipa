package pe.apio.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.red.DespachoApi
import pe.apio.mobile.red.DespachoApiException

// Cada cuanto se consulta si el despachador asigno una emergencia a esta ambulancia.
internal const val SONDEO_DESPACHO_MS = 10_000L

// Minimo entre dos envios de ubicacion al servidor (el GPS puede emitir mas seguido).
private val INTERVALO_UBICACION = 5.seconds

data class DespachoUiState(
    val sesion: SesionDespacho? = null,
    val ambulancia: AmbulanciaDto? = null,
    /** La emergencia ASIGNADA o EN_RUTA de mi ambulancia, si hay. */
    val emergencia: EmergenciaDto? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val ubicacionEnviada: Boolean = false,
)

/**
 * ViewModel del modo conductor (idea A de la integracion con apio-microservicios):
 * inicia sesion en el gateway, manda la ubicacion GPS real de la ambulancia,
 * consulta la emergencia que le asignaron y avanza su estado (EN_RUTA, ATENDIDA).
 * [api] es null en el @Preview: la pantalla avisa que no esta disponible.
 */
class DespachoViewModel(private val api: DespachoApi?) : ViewModel() {

    private val _uiState = MutableStateFlow(DespachoUiState())
    val uiState: StateFlow<DespachoUiState> = _uiState.asStateFlow()

    val disponible: Boolean get() = api != null

    private var sondeoJob: Job? = null
    private var marcaUltimoEnvio: TimeMark? = null

    fun iniciarSesion(email: String, password: String) {
        val servicio = api ?: return
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensaje = null) }
            try {
                val sesion = servicio.login(email.trim(), password)
                if (sesion.rol != "CONDUCTOR") {
                    _uiState.update {
                        it.copy(cargando = false, mensaje = "Esta pantalla es para conductores (tu rol es ${sesion.rol})")
                    }
                    return@launch
                }
                val ambulancia = servicio.miAmbulancia(sesion.token)
                _uiState.update { it.copy(sesion = sesion, ambulancia = ambulancia, cargando = false) }
                iniciarSondeo()
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                val texto = if (e.codigo == 401) "Correo o contrasena incorrectos" else e.message
                _uiState.update { it.copy(cargando = false, mensaje = texto) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, mensaje = "No se pudo conectar con el servidor") }
            }
        }
    }

    fun cerrarSesion(mensaje: String? = null) {
        sondeoJob?.cancel()
        sondeoJob = null
        marcaUltimoEnvio = null
        _uiState.value = DespachoUiState(mensaje = mensaje)
    }

    /** Consulta ya (boton Actualizar); el sondeo automatico hace lo mismo cada 10 s. */
    fun refrescar() {
        viewModelScope.launch { consultarEmergencia() }
    }

    /** EN_RUTA o ATENDIDA: el conductor avanza su emergencia (no puede cancelarla). */
    fun avanzar(estado: String) {
        val sesion = _uiState.value.sesion ?: return
        val servicio = api ?: return
        val emergencia = _uiState.value.emergencia ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensaje = null) }
            try {
                servicio.cambiarEstado(sesion.token, emergencia.id, estado)
                _uiState.update { it.copy(cargando = false) }
                consultarEmergencia()
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                if (e.codigo == 401) cerrarSesion("Tu sesion expiro, inicia sesion otra vez")
                else _uiState.update { it.copy(cargando = false, mensaje = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, mensaje = "No se pudo actualizar la emergencia") }
            }
        }
    }

    /** Lo llama App() con cada posicion del GPS real; se manda como maximo una cada 5 s. */
    fun reportarUbicacion(latitud: Double, longitud: Double) {
        val sesion = _uiState.value.sesion ?: return
        val ambulancia = _uiState.value.ambulancia ?: return
        val servicio = api ?: return
        val marca = marcaUltimoEnvio
        if (marca != null && marca.elapsedNow() < INTERVALO_UBICACION) return
        marcaUltimoEnvio = TimeSource.Monotonic.markNow()
        viewModelScope.launch {
            try {
                servicio.actualizarUbicacion(sesion.token, ambulancia.id, latitud, longitud)
                _uiState.update { it.copy(ubicacionEnviada = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                if (e.codigo == 401) cerrarSesion("Tu sesion expiro, inicia sesion otra vez")
            } catch (_: Exception) {
                // sin red: se reintenta con la proxima posicion
            }
        }
    }

    private fun iniciarSondeo() {
        sondeoJob?.cancel()
        sondeoJob = viewModelScope.launch {
            while (isActive) {
                consultarEmergencia()
                delay(SONDEO_DESPACHO_MS)
            }
        }
    }

    private suspend fun consultarEmergencia() {
        val sesion = _uiState.value.sesion ?: return
        val ambulancia = _uiState.value.ambulancia ?: return
        val servicio = api ?: return
        try {
            val lista = servicio.emergencias(sesion.token)
            val mia = lista
                .filter { it.ambulanciaAsignadaId == ambulancia.id && (it.estado == "ASIGNADA" || it.estado == "EN_RUTA") }
                .maxByOrNull { it.id }
            _uiState.update { it.copy(emergencia = mia) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DespachoApiException) {
            if (e.codigo == 401) cerrarSesion("Tu sesion expiro, inicia sesion otra vez")
        } catch (_: Exception) {
            // sin red: queda lo ultimo que se sabia y el sondeo reintenta
        }
    }

    override fun onCleared() {
        api?.cerrar()
    }
}
