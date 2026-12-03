package pe.apio.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.PreferenciasMapa
import pe.apio.mobile.datos.PreferenciasMapaEnMemoria
import pe.apio.mobile.ia.EvaluacionRiesgo
import pe.apio.mobile.ia.evaluarRiesgo
import pe.apio.mobile.mapa.siguienteRumbo
import pe.apio.mobile.modelo.AvenidaTrafico
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.ui.EstadoPantalla
import pe.apio.mobile.ui.EstadoRuta

// Cerro Colorado, zona de origen del corredor (mismo punto que
// ORIGEN_INICIAL en frontend/src/App.jsx).
private val ORIGEN_INICIAL = LatLon(-16.3833, -71.55)

// Mismo intervalo que TRAFICO_INTERVALO_MS en frontend/src/App.jsx.
private const val TRAFICO_INTERVALO_MS = 25_000L

/**
 * Todo lo que la pantalla necesita para dibujarse, en un solo objeto
 * inmutable. La UI solo lee esto: nunca modifica el estado directamente.
 */
data class MapaUiState(
    val origen: LatLon = ORIGEN_INICIAL,
    // Hacia donde apunta la ambulancia, en grados (0 = norte). Orienta el
    // icono y, en modo navegacion, la camara del mapa.
    val rumbo: Float = 0f,
    val estado: EstadoPantalla = EstadoPantalla.Vacio,
    val trafico: List<AvenidaTrafico> = emptyList(),
    val riesgo: EvaluacionRiesgo? = null,
    val recomendacion: EstadoRecomendacion? = null,
    // Nombre del hospital al que se acaba de llegar con el GPS real; la
    // pantalla lo anuncia y luego llama a confirmarLlegada(). null = nada.
    val llegadaA: String? = null,
    // Capa de trafico en vivo (TomTom) del mapa, persistida con DataStore.
    val traficoActivo: Boolean = false,
    // Camara inclinada (pitch) tambien en modo planificacion, no solo al navegar.
    val mapa3DActivo: Boolean = false,
    // Mostrar centros de salud sin emergencia ademas de los hospitales.
    val verTodosLosCentros: Boolean = false,
    // ---- Ajustes de Configuracion (persistidos con DataStore) ----
    val reporteVozActivo: Boolean = true,
    val vozAsistenteActivo: Boolean = true,
    val avisoContraflujo: Boolean = true,
    val avisoCruceRojo: Boolean = true,
    val sirenaSincronizada: Boolean = false,
    val ahorroDatos: Boolean = false,
    val vozReporteId: String = pe.apio.mobile.voz.VocesDisponibles.PORDEFECTO,
    // true cuando al abrir la app se retomo un traslado que habia quedado a
    // medias: la pantalla vuelve a prender el GPS real (modo conduccion) y
    // llama a confirmarTrasladoRetomado().
    val trasladoRetomado: Boolean = false,
    // El paramedico ya entro antes: la app salta el login (ver App).
    val paramedicoRecordado: Boolean = false,
)

/** Estado de la recomendacion del LLM (Gemini, via backend). Si no esta
 * disponible, el panel se queda solo con el mensaje de la heuristica local. */
sealed interface EstadoRecomendacion {
    data object Cargando : EstadoRecomendacion
    data class Lista(val texto: String) : EstadoRecomendacion
    data object NoDisponible : EstadoRecomendacion
}

/** Recalcula el riesgo IA (ver pe.apio.mobile.ia.EstimadorRiesgo) a partir
 * del estado actual: solo tiene sentido con una ruta ya calculada, y debe
 * reaccionar tanto a una ruta nueva como a un refresco de trafico. */
private fun MapaUiState.conRiesgoRecalculado(): MapaUiState {
    val exito = estado as? EstadoPantalla.Exito ?: return copy(riesgo = null)
    return copy(riesgo = evaluarRiesgo(exito.ruta, trafico))
}

/**
 * ViewModel de la pantalla del mapa (la V del MVVM es [pe.apio.mobile.App] y
 * los paneles; la M son los modelos y el [ApioRepository]).
 *
 * Flujo unidireccional: la UI llama a las funciones publicas (eventos) y
 * observa [uiState]. Sobrevive a rotaciones, asi que ya no se pierde la ruta
 * ni se reinicia el sondeo cuando la Activity se recrea.
 */
class MapaViewModel(
    private val repositorio: ApioRepository,
    private val preferencias: PreferenciasMapa = PreferenciasMapaEnMemoria(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(MapaUiState())
    val uiState: StateFlow<MapaUiState> = _uiState.asStateFlow()

    // Pedido de ruta en curso. Se cancela si el usuario toca otro hospital o
    // mueve el origen, para que una respuesta vieja no pise la nueva.
    private var rutaJob: Job? = null

    // Pedido al LLM en curso y la situacion (destino + nivel de riesgo) para
    // la que se pidio. Solo se vuelve a llamar a la IA cuando esa situacion
    // cambia, no en cada sondeo de 25 s (cuida la cuota del free tier).
    private var iaJob: Job? = null
    private var claveRecomendacion: String? = null

    init {
        iniciarSondeo()
        viewModelScope.launch {
            preferencias.traficoActivo.collect { activo ->
                _uiState.update { it.copy(traficoActivo = activo) }
            }
        }
        viewModelScope.launch {
            preferencias.mapa3DActivo.collect { activo ->
                _uiState.update { it.copy(mapa3DActivo = activo) }
            }
        }
        viewModelScope.launch {
            preferencias.verTodosLosCentros.collect { activo ->
                _uiState.update { it.copy(verTodosLosCentros = activo) }
            }
        }
        viewModelScope.launch {
            preferencias.reporteVozActivo.collect { activo -> _uiState.update { it.copy(reporteVozActivo = activo) } }
        }
        viewModelScope.launch {
            preferencias.vozAsistenteActivo.collect { activo -> _uiState.update { it.copy(vozAsistenteActivo = activo) } }
        }
        viewModelScope.launch {
            preferencias.avisoContraflujo.collect { activo -> _uiState.update { it.copy(avisoContraflujo = activo) } }
        }
        viewModelScope.launch {
            preferencias.avisoCruceRojo.collect { activo -> _uiState.update { it.copy(avisoCruceRojo = activo) } }
        }
        viewModelScope.launch {
            preferencias.sirenaSincronizada.collect { activo -> _uiState.update { it.copy(sirenaSincronizada = activo) } }
        }
        viewModelScope.launch {
            preferencias.ahorroDatos.collect { activo -> _uiState.update { it.copy(ahorroDatos = activo) } }
        }
        viewModelScope.launch {
            preferencias.vozReporteId.collect { id -> _uiState.update { it.copy(vozReporteId = id) } }
        }
        viewModelScope.launch {
            preferencias.paramedicoRecordado.collect { recordado ->
                _uiState.update { it.copy(paramedicoRecordado = recordado) }
            }
        }
    }

    // ---- Eventos que llegan desde la UI ----

    /** FAB del mapa: prende o apaga la capa de trafico de TomTom. Se
     * persiste con DataStore, asi que [preferencias.traficoActivo] (ver
     * init) actualiza el estado solo cuando termine de guardarse. */
    fun alternarTrafico() {
        viewModelScope.launch {
            preferencias.guardarTraficoActivo(!_uiState.value.traficoActivo)
        }
    }

    /** Switch "Mapa 3D" de Configuración: inclina la cámara también en modo
     * planificación (en navegación ya se inclina sola, sin este ajuste). */
    fun alternarMapa3D() {
        viewModelScope.launch {
            preferencias.guardarMapa3DActivo(!_uiState.value.mapa3DActivo)
        }
    }

    /** Switch "Centros de salud" de Configuración (y chip "Todos" del mapa). */
    fun alternarTodosLosCentros() {
        viewModelScope.launch {
            preferencias.guardarVerTodosLosCentros(!_uiState.value.verTodosLosCentros)
        }
    }

    /** Switch "Reporte por voz" de Configuración: habilita/oculta el botón de micrófono. */
    fun alternarReporteVoz() {
        viewModelScope.launch { preferencias.guardarReporteVozActivo(!_uiState.value.reporteVozActivo) }
    }

    /** Switch "Voz del asistente" de Configuración: silencia los avisos hablados del modo conducción. */
    fun alternarVozAsistente() {
        viewModelScope.launch { preferencias.guardarVozAsistenteActivo(!_uiState.value.vozAsistenteActivo) }
    }

    /** Switch "Aviso de contraflujo": oculta ese chip de privilegio en la hoja de ruta. */
    fun alternarAvisoContraflujo() {
        viewModelScope.launch { preferencias.guardarAvisoContraflujo(!_uiState.value.avisoContraflujo) }
    }

    /** Switch "Aviso de cruce en rojo": oculta ese chip de privilegio en la hoja de ruta. */
    fun alternarAvisoCruceRojo() {
        viewModelScope.launch { preferencias.guardarAvisoCruceRojo(!_uiState.value.avisoCruceRojo) }
    }

    /** Switch "Sirena sincronizada": persistido, sin hardware que sincronizar todavía (ver informe final). */
    fun alternarSirenaSincronizada() {
        viewModelScope.launch { preferencias.guardarSirenaSincronizada(!_uiState.value.sirenaSincronizada) }
    }

    /** Switch "Ahorro de datos": con esto activo, el sondeo de tráfico/ETA
     * (ver [iniciarSondeo]) espera 3 veces más entre pedidos. */
    fun alternarAhorroDatos() {
        viewModelScope.launch { preferencias.guardarAhorroDatos(!_uiState.value.ahorroDatos) }
    }

    /** Selector "Idioma de voz" (en realidad, timbre) de Configuración. */
    fun elegirVozReporte(id: String) {
        viewModelScope.launch { preferencias.guardarVozReporteId(id) }
    }

    fun seleccionarHospital(hospital: Hospital) {
        rutaJob?.cancel()
        trasladoRegistrado = null
        origenUltimoRecalculo = _uiState.value.origen
        reiniciarRecomendacion()
        _uiState.update {
            it.copy(estado = EstadoPantalla.Cargando(hospital), recomendacion = null, llegadaA = null)
        }
        val origen = _uiState.value.origen
        rutaJob = viewModelScope.launch {
            try {
                val ruta = repositorio.obtenerRuta(origen, hospital)
                _uiState.update { it.copy(estado = EstadoPantalla.Exito(ruta)).conRiesgoRecalculado() }
                revisarRecomendacion()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                recordarDestino(null)
                _uiState.update {
                    it.copy(
                        estado = EstadoPantalla.Error(
                            e.message ?: "No se pudo calcular la ruta",
                            hospital,
                        ),
                    )
                }
            }
        }
    }

    fun moverOrigen(nuevoOrigen: LatLon) {
        rutaJob?.cancel()
        recordarDestino(null)
        reiniciarRecomendacion()
        _uiState.update {
            it.copy(origen = nuevoOrigen, estado = EstadoPantalla.Vacio, riesgo = null, recomendacion = null)
        }
    }

    // Ultimo punto desde el que se recalculo la ruta con el GPS real.
    private var origenUltimoRecalculo: LatLon? = null
    private var gpsJob: Job? = null

    // Destino del traslado ya guardado en el historial (uno por viaje, no uno
    // por cada recalculo de la ruta). Se limpia al elegir otro hospital.
    private var trasladoRegistrado: String? = null

    // Va despues de las propiedades que usa (trasladoRegistrado, gpsJob...):
    // los init y los inicializadores corren en el orden en que se declaran.
    init {
        retomarTrasladoGuardado()
    }

    /**
     * Posicion GPS real (SeguimientoUbicacionServicio). A diferencia de
     * [moverOrigen] (tocar el mapa), NO borra la ruta activa: mueve la
     * ambulancia y, si ya avanzo lo suficiente, recalcula la ruta en silencio
     * desde la nueva posicion hacia el mismo hospital.
     *
     * [rumboGps] y [velocidadMs] son opcionales (el GPS no siempre los da):
     * con ellos o sin ellos se actualiza el rumbo de la ambulancia, que no
     * cambia mientras esta detenida (ver [siguienteRumbo]).
     */
    fun actualizarUbicacionReal(nuevoOrigen: LatLon, rumboGps: Float? = null, velocidadMs: Float? = null) {
        _uiState.update {
            it.copy(
                origen = nuevoOrigen,
                rumbo = siguienteRumbo(it.origen, nuevoOrigen, it.rumbo, rumboGps, velocidadMs),
            )
        }
        val exito = _uiState.value.estado as? EstadoPantalla.Exito ?: return

        // El traslado empieza de verdad con el primer punto GPS real sobre una
        // ruta activa ("Ir ahora"); solo mirar la ruta de un hospital ya no
        // suma un traslado al historial.
        if (trasladoRegistrado != exito.ruta.destino.nombre) {
            trasladoRegistrado = exito.ruta.destino.nombre
            registrarEnHistorial(exito.ruta)
            // Solo un viaje empezado se retoma al reabrir la app; mirar la
            // ruta de un hospital no prende el GPS la proxima vez.
            recordarDestino(exito.ruta.destino.nombre)
        }

        // Llegada: a pocos metros del hospital o del final de la ruta (la
        // puerta por donde entra la ambulancia) el traslado se cierra solo.
        val hospital = exito.ruta.destino
        val finDeRuta = exito.ruta.puntos.lastOrNull() ?: hospital.posicion
        val faltanM = minOf(
            distanciaAproxM(nuevoOrigen, hospital.posicion),
            distanciaAproxM(nuevoOrigen, finDeRuta),
        )
        if (faltanM < DISTANCIA_LLEGADA_M) {
            rutaJob?.cancel()
            recordarDestino(null)
            gpsJob?.cancel()
            reiniciarRecomendacion()
            _uiState.update {
                it.copy(
                    estado = EstadoPantalla.Vacio,
                    riesgo = null,
                    recomendacion = null,
                    llegadaA = hospital.nombre,
                )
            }
            return
        }

        val anterior = origenUltimoRecalculo
        if (anterior != null && distanciaAproxM(anterior, nuevoOrigen) < DISTANCIA_RECALCULO_M) return
        if (gpsJob?.isActive == true) return
        origenUltimoRecalculo = nuevoOrigen
        val destino = exito.ruta.destino
        gpsJob = viewModelScope.launch {
            try {
                val nueva = repositorio.obtenerRuta(nuevoOrigen, destino)
                _uiState.update { actual ->
                    val estadoActual = actual.estado
                    if (estadoActual is EstadoPantalla.Exito && estadoActual.ruta.destino.nombre == destino.nombre) {
                        actual.copy(estado = EstadoPantalla.Exito(nueva)).conRiesgoRecalculado()
                    } else {
                        actual
                    }
                }
                revisarRecomendacion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // sin red: la ambulancia se sigue moviendo sobre la ruta vieja
            }
        }
    }

    /** La pantalla ya mostro (y dijo) el aviso de llegada. */
    fun confirmarLlegada() {
        _uiState.update { it.copy(llegadaA = null) }
    }

    fun cerrarPanel() {
        rutaJob?.cancel()
        recordarDestino(null)
        reiniciarRecomendacion()
        _uiState.update { it.copy(estado = EstadoPantalla.Vacio, riesgo = null, recomendacion = null) }
    }

    // ---- Traslado a medias (la app se cerro durante el viaje) ----

    /** "Ingresar" como paramedico (true) o "Cambiar de rol" en Perfil (false).
     * El estado cambia al toque, antes de que DataStore termine de guardar:
     * si no, al volver al login la app lo veria todavia recordado y saltaria
     * otra vez al mapa. */
    fun recordarParamedico(recordado: Boolean) {
        _uiState.update { it.copy(paramedicoRecordado = recordado) }
        viewModelScope.launch {
            try {
                preferencias.guardarParamedicoRecordado(recordado)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    fun confirmarTrasladoRetomado() {
        _uiState.update { it.copy(trasladoRetomado = false) }
    }

    private fun recordarDestino(nombre: String?) {
        viewModelScope.launch {
            try {
                preferencias.guardarDestinoActivo(nombre)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // best-effort: sin esto solo se pierde poder retomar el viaje
            }
        }
    }

    /** Si al cerrarse la app habia una ruta activa, la vuelve a mostrar con la
     * copia de Room (sin esperar a la red); el sondeo de 25 s y el GPS real la
     * actualizan despues desde la posicion actual. */
    private fun retomarTrasladoGuardado() {
        viewModelScope.launch {
            try {
                val nombre = preferencias.destinoActivo.first() ?: return@launch
                val ruta = repositorio.obtenerRutaGuardada(nombre)
                if (ruta == null) {
                    recordarDestino(null)
                    return@launch
                }
                // Si el usuario ya eligio otra cosa mientras tanto, no se pisa.
                if (_uiState.value.estado !is EstadoPantalla.Vacio) return@launch
                // Es el mismo viaje: no suma otro traslado al historial.
                trasladoRegistrado = nombre
                _uiState.update {
                    it.copy(estado = EstadoPantalla.Exito(ruta), trasladoRetomado = true).conRiesgoRecalculado()
                }
                revisarRecomendacion()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    // ---- Historial de traslados ----

    /** Un traslado por viaje real (ver [actualizarUbicacionReal]), no por
     * cada ruta consultada ni por los refrescos automaticos de 25 s. */
    private fun registrarEnHistorial(ruta: EstadoRuta) {
        viewModelScope.launch {
            try {
                repositorio.registrarTraslado(ruta)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // best-effort: un fallo del historial no afecta la ruta
            }
        }
    }


    // ---- Recomendacion del LLM ----

    private fun reiniciarRecomendacion() {
        iaJob?.cancel()
        claveRecomendacion = null
    }

    /** Pide una recomendacion nueva al LLM solo si hay ruta + riesgo y la
     * situacion cambio desde la ultima vez (otro destino u otro nivel). */
    private fun revisarRecomendacion() {
        val actual = _uiState.value
        val ruta = (actual.estado as? EstadoPantalla.Exito)?.ruta ?: return
        val riesgo = actual.riesgo ?: return
        val clave = "${ruta.destino.nombre}|${riesgo.nivel}"
        if (clave == claveRecomendacion) return
        claveRecomendacion = clave

        iaJob?.cancel()
        _uiState.update { it.copy(recomendacion = EstadoRecomendacion.Cargando) }
        iaJob = viewModelScope.launch {
            val nuevo = try {
                EstadoRecomendacion.Lista(repositorio.obtenerRecomendacionIa(ruta, actual.trafico, riesgo))
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // sin key, sin red o cuota agotada: la heuristica local sigue
                // en pantalla, asi que no se muestra ningun error
                EstadoRecomendacion.NoDisponible
            }
            _uiState.update { it.copy(recomendacion = nuevo) }
        }
    }

    // ---- Sondeo de trafico + auto-refresh del ETA ----

    private fun iniciarSondeo() {
        viewModelScope.launch {
            while (true) {
                try {
                    val trafico = repositorio.obtenerTrafico()
                    _uiState.update { it.copy(trafico = trafico).conRiesgoRecalculado() }
                    revisarRecomendacion()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // silencioso: un fallo en el sondeo no debe tirar abajo el
                    // panel que ya se esta mostrando
                }

                refrescarRutaActiva()
                val espera = if (_uiState.value.ahorroDatos) TRAFICO_INTERVALO_MS * 3 else TRAFICO_INTERVALO_MS
                delay(espera)
            }
        }
    }

    /** Si hay una ruta activa, la vuelve a pedir en silencio (sin pasar por
     * Cargando) para que el ETA se actualice solo con el trafico mas
     * reciente. El camino (`puntos`) no cambia: el trafico ajusta el ETA, no
     * la ruta. */
    private suspend fun refrescarRutaActiva() {
        val inicial = _uiState.value
        val exito = inicial.estado as? EstadoPantalla.Exito ?: return
        val destino = exito.ruta.destino

        try {
            val nueva = repositorio.obtenerRuta(inicial.origen, destino)
            _uiState.update { actual ->
                val estadoActual = actual.estado
                // Solo se aplica si el usuario sigue viendo la misma ruta.
                if (estadoActual is EstadoPantalla.Exito &&
                    estadoActual.ruta.destino.nombre == destino.nombre
                ) {
                    actual.copy(
                        estado = EstadoPantalla.Exito(
                            estadoActual.ruta.copy(
                                tiempoS = nueva.tiempoS,
                                tiempoSConTrafico = nueva.tiempoSConTrafico,
                                privilegiosCruzados = nueva.privilegiosCruzados,
                                avenidasTraficoCruzadas = nueva.avenidasTraficoCruzadas,
                            ),
                        ),
                    ).conRiesgoRecalculado()
                } else {
                    actual
                }
            }
            revisarRecomendacion()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // silencioso: no pisar una ruta ya mostrada por un fallo de esta
            // actualizacion periodica
        }
    }

}

private const val DISTANCIA_RECALCULO_M = 40.0

// A menos de esto del destino se da el traslado por terminado.
private const val DISTANCIA_LLEGADA_M = 40.0

/** Distancia aproximada en metros (equirectangular: sobra para tramos cortos). */
private fun distanciaAproxM(a: LatLon, b: LatLon): Double {
    val radLat = (a.lat + b.lat) / 2 * kotlin.math.PI / 180
    val dx = (b.lon - a.lon) * 111_320.0 * kotlin.math.cos(radLat)
    val dy = (b.lat - a.lat) * 110_540.0
    return kotlin.math.sqrt(dx * dx + dy * dy)
}
