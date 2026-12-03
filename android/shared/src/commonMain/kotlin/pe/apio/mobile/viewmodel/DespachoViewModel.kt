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
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.CaminoDespacho
import pe.apio.mobile.datos.SesionStore
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.red.DespachoApi
import pe.apio.mobile.red.DespachoApiException

// Cada cuanto se consulta si el despachador asigno una emergencia a esta ambulancia.
internal const val SONDEO_DESPACHO_MS = 10_000L

// Minimo entre dos envios de ubicacion al servidor (el GPS puede emitir mas seguido).
private val INTERVALO_UBICACION = 5.seconds

// Con el GPS activo se envia la posicion cada tanto aunque la ambulancia no se
// mueva: asi la web sabe que el conductor sigue conectado.
internal const val LATIDO_UBICACION_MS = 10_000L

// Cada cuanto se recalcula la ruta del conductor mientras se mueve.
private val INTERVALO_RUTA = 30.seconds

data class DespachoUiState(
    val sesion: SesionDespacho? = null,
    val ambulancia: AmbulanciaDto? = null,
    /** La emergencia ASIGNADA o EN_RUTA de mi ambulancia, si hay. */
    val emergencia: EmergenciaDto? = null,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val ubicacionEnviada: Boolean = false,
    /** Ultima posicion del GPS real, para el mapa del conductor. */
    val posicion: LatLon? = null,
    val rumbo: Float = 0f,
    val camino: CaminoDespacho? = null,
    val errorRuta: String? = null,
    /** Con el paciente recogido, la ruta cambia hacia el hospital base. */
    val pacienteABordo: Boolean = false,
    val hospitalBase: Hospital? = null,
) {
    /** A donde tiene que ir el conductor ahora. */
    val destino: LatLon?
        get() = emergencia?.let { e ->
            if (pacienteABordo) hospitalBase?.posicion else LatLon(e.latitud, e.longitud)
        }
}

// Palabras que no distinguen un establecimiento de otro.
private val PALABRAS_GENERICAS = setOf("HOSPITAL", "REGIONAL", "NACIONAL", "CLINICA", "CENTRO", "SALUD", "DE", "DEL", "LA", "EL")

private fun palabrasClave(nombre: String): Set<String> =
    nombre.uppercase()
        .replace('Á', 'A').replace('É', 'E').replace('Í', 'I').replace('Ó', 'O').replace('Ú', 'U')
        .split(Regex("[^A-ZÑ0-9]+"))
        .filter { it.isNotEmpty() && it !in PALABRAS_GENERICAS }
        .toSet()

/** El servidor de despacho y el de rutas no escriben igual los nombres
 * ("Hospital X" / "Hospital Regional X"): se comparan las palabras propias. */
internal fun buscarHospitalBase(nombre: String, hospitales: List<Hospital>): Hospital? {
    hospitales.find { it.nombre.trim().equals(nombre.trim(), ignoreCase = true) }?.let { return it }
    val buscadas = palabrasClave(nombre)
    if (buscadas.isEmpty()) return null
    return hospitales
        .filter { palabrasClave(it.nombre).containsAll(buscadas) }
        .minByOrNull { palabrasClave(it.nombre).size }
}

/**
 * ViewModel del modo conductor (idea A de la integracion con apio-microservicios):
 * inicia sesion en el gateway, manda la ubicacion GPS real de la ambulancia,
 * consulta la emergencia que le asignaron y avanza su estado (EN_RUTA, ATENDIDA).
 * [api] es null en el @Preview: la pantalla avisa que no esta disponible.
 */
class DespachoViewModel(
    private val api: DespachoApi?,
    private val repositorio: ApioRepository? = null,
    private val sesiones: SesionStore? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DespachoUiState())
    val uiState: StateFlow<DespachoUiState> = _uiState.asStateFlow()

    val disponible: Boolean get() = api != null

    private var sondeoJob: Job? = null
    private var marcaUltimoEnvio: TimeMark? = null
    private var claveRuta: String? = null
    private var marcaRuta: TimeMark? = null
    private var latidoJob: Job? = null

    init {
        // si el token ya vencio, la primera consulta devuelve 401 y se vuelve al login
        sesiones?.leer()?.takeIf { it.rol == "CONDUCTOR" && api != null }?.let { guardada ->
            _uiState.update { it.copy(sesion = guardada) }
            iniciarSondeo()
        }
    }

    fun iniciarSesion(email: String, password: String) =
        entrar(mensaje401 = "Correo o contrasena incorrectos") { it.login(email.trim(), password) }

    /** [idToken] sale del selector de cuentas de Google del telefono. Si el
     * correo no esta registrado, el backend responde 401 con un mensaje claro. */
    fun iniciarSesionGoogle(idToken: String) = entrar(mensaje401 = null) { it.loginGoogle(idToken) }

    /** Error que ocurrio antes de llegar al backend (ej. el selector de cuentas). */
    fun mostrarError(mensaje: String) {
        _uiState.update { it.copy(cargando = false, mensaje = mensaje) }
    }

    private fun entrar(mensaje401: String?, pedirSesion: suspend (DespachoApi) -> SesionDespacho) {
        val servicio = api ?: return
        if (_uiState.value.cargando) return
        viewModelScope.launch {
            _uiState.update { it.copy(cargando = true, mensaje = null) }
            try {
                val sesion = pedirSesion(servicio)
                if (sesion.rol != "CONDUCTOR") {
                    _uiState.update {
                        it.copy(cargando = false, mensaje = "Esta pantalla es para conductores (tu rol es ${sesion.rol})")
                    }
                    return@launch
                }
                val ambulancia = servicio.miAmbulancia(sesion.token)
                sesiones?.guardar(sesion)
                _uiState.update { it.copy(sesion = sesion, ambulancia = ambulancia, cargando = false) }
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
        seguimiento(false)
        marcaUltimoEnvio = null
        claveRuta = null
        marcaRuta = null
        // solo borra la sesion propia, no la que haya guardado la central
        if (_uiState.value.sesion != null) sesiones?.borrar()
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
                if (e.codigo == 401) cerrarSesion("Tu sesión expiró, inicia sesión otra vez")
                else _uiState.update { it.copy(cargando = false, mensaje = e.message) }
            } catch (e: Exception) {
                _uiState.update { it.copy(cargando = false, mensaje = "No se pudo actualizar la emergencia") }
            }
        }
    }

    /** Lo llama App() con cada posicion del GPS real; se manda como maximo una cada 5 s. */
    fun reportarUbicacion(latitud: Double, longitud: Double, rumbo: Float = 0f) {
        if (_uiState.value.sesion == null) return
        _uiState.update { it.copy(posicion = LatLon(latitud, longitud), rumbo = rumbo) }
        actualizarRuta()
        val marca = marcaUltimoEnvio
        if (marca != null && marca.elapsedNow() < INTERVALO_UBICACION) return
        enviarUbicacion()
    }

    /** GPS activado o detenido por el conductor. */
    fun seguimiento(activo: Boolean) {
        if (!activo) {
            latidoJob?.cancel()
            latidoJob = null
            return
        }
        if (latidoJob?.isActive == true) return
        latidoJob = viewModelScope.launch {
            while (isActive) {
                delay(LATIDO_UBICACION_MS)
                enviarUbicacion()
            }
        }
    }

    /** Manda la ultima posicion conocida. */
    private fun enviarUbicacion() {
        val sesion = _uiState.value.sesion ?: return
        val ambulancia = _uiState.value.ambulancia ?: return
        val posicion = _uiState.value.posicion ?: return
        val servicio = api ?: return
        marcaUltimoEnvio = TimeSource.Monotonic.markNow()
        viewModelScope.launch {
            try {
                servicio.actualizarUbicacion(sesion.token, ambulancia.id, posicion.lat, posicion.lon)
                _uiState.update { it.copy(ubicacionEnviada = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DespachoApiException) {
                if (e.codigo == 401) cerrarSesion("Tu sesión expiró, inicia sesión otra vez")
            } catch (_: Exception) {
                // sin red: se reintenta con la proxima posicion
            }
        }
    }

    /** El conductor recogio al paciente: la ruta pasa a su hospital base. */
    fun recogerPaciente() {
        val repo = repositorio ?: return
        val nombre = _uiState.value.ambulancia?.hospitalBaseNombre ?: return
        viewModelScope.launch {
            val hospital = try {
                buscarHospitalBase(nombre, repo.obtenerHospitales().hospitales)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (hospital == null) {
                _uiState.update { it.copy(mensaje = "No se encontro la ubicacion de $nombre") }
                return@launch
            }
            _uiState.update { it.copy(pacienteABordo = true, hospitalBase = hospital, mensaje = null) }
            actualizarRuta()
        }
    }

    /** Pide la ruta si cambio el destino o si ya paso un rato. */
    private fun actualizarRuta() {
        val repo = repositorio ?: return
        val estado = _uiState.value
        val emergencia = estado.emergencia
        val destino = estado.destino
        if (emergencia == null || destino == null) {
            claveRuta = null
            _uiState.update { it.copy(camino = null, errorRuta = null) }
            return
        }
        val origen = estado.posicion
            ?: estado.ambulancia?.let { LatLon(it.latitud, it.longitud) }
            ?: return
        val clave = "${emergencia.id}-${estado.pacienteABordo}-${estado.posicion != null}"
        val cambio = clave != claveRuta
        val marca = marcaRuta
        if (!cambio && marca != null && marca.elapsedNow() < INTERVALO_RUTA) return
        claveRuta = clave
        marcaRuta = TimeSource.Monotonic.markNow()
        if (cambio) _uiState.update { it.copy(camino = null, errorRuta = null) }
        viewModelScope.launch {
            try {
                val camino = repo.obtenerCamino(origen, destino)
                if (claveRuta == clave) _uiState.update { it.copy(camino = camino, errorRuta = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (claveRuta == clave) _uiState.update { it.copy(errorRuta = "No se pudo calcular la ruta") }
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
        val servicio = api ?: return
        try {
            // con una sesion recordada la ambulancia todavia no se leyo
            val ambulancia = _uiState.value.ambulancia
                ?: servicio.miAmbulancia(sesion.token).also { a -> _uiState.update { it.copy(ambulancia = a) } }
            val lista = servicio.emergencias(sesion.token)
            val mia = lista
                .filter { it.ambulanciaAsignadaId == ambulancia.id && (it.estado == "ASIGNADA" || it.estado == "EN_RUTA") }
                .maxByOrNull { it.id }
            _uiState.update {
                if (it.emergencia?.id == mia?.id) it.copy(emergencia = mia)
                else it.copy(emergencia = mia, pacienteABordo = false, hospitalBase = null)
            }
            // el estado de la ambulancia cambia en el servidor (asignada, libre): se vuelve a leer
            val actual = servicio.miAmbulancia(sesion.token)
            _uiState.update { it.copy(ambulancia = actual) }
            actualizarRuta()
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
