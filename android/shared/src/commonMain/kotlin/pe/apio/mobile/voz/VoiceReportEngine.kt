package pe.apio.mobile.voz

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Quien hablo en un turno de la transcripcion en vivo. */
enum class Hablante { PARAMEDICO, ASISTENTE }

data class TurnoTranscripcion(val hablante: Hablante, val texto: String)

/** Datos de la ruta activa que el reporte copia sin preguntar (ver
 * [ReportePrehospitalario.hospitalDestino] y [ReportePrehospitalario.etaMinutos]).
 * [vozId] es la voz prebuilt de Gemini Live elegida en Configuracion (ver
 * [VocesDisponibles]); los motores que no la usan (ClassicPipelineEngine, el
 * nulo) la ignoran sin problema. */
data class ContextoReporte(
    val hospitalDestino: String,
    val etaMinutos: Int,
    val vozId: String = VocesDisponibles.PORDEFECTO,
)

/** Voces prebuilt de Gemini Live (ver developer.android.com/ai/gemini/live) que
 * se ofrecen en Configuracion. Son solo timbres distintos: el modelo siempre
 * responde en el idioma en que le hablan, asi que no hay una voz "en español"
 * separada -- no existe tal configuracion en la API. */
object VocesDisponibles {
    const val PORDEFECTO = "Fenrir"
    val lista = listOf("Fenrir", "Puck", "Kore", "Aoede", "Charon")
}

/** Estado de la sesion de voz, para que la pantalla sepa que mostrar. */
sealed interface EstadoSesionVoz {
    data object Inactiva : EstadoSesionVoz
    data object Conectando : EstadoSesionVoz
    data object Escuchando : EstadoSesionVoz
    data class Error(val mensaje: String) : EstadoSesionVoz
    data object Finalizada : EstadoSesionVoz
}

/**
 * Motor del reporte prehospitalario por voz. Dos implementaciones posibles
 * detras de esta misma interfaz, elegidas por MainActivity (nunca por el
 * ViewModel ni la UI):
 *  - GeminiLiveEngine (androidApp, Fase 2): Firebase AI Logic + Gemini Live
 *    API, audio bidireccional real. Es la Opcion A del plan.
 *  - ClassicPipelineEngine (androidApp, Fase 3): SpeechRecognizer -> Gemini
 *    en modo texto -> TextToSpeech. Respaldo si la Live API no esta
 *    disponible (preview, cuota, sin Firebase).
 *
 * Ninguna implementacion sabe de Compose ni de Room: [pe.apio.mobile.viewmodel.ReporteVozViewModel]
 * observa estos tres flujos y decide que hacer con ellos (guardar borrador,
 * mostrar error, etc).
 */
interface VoiceReportEngine {
    val estadoSesion: StateFlow<EstadoSesionVoz>
    val transcripcion: StateFlow<List<TurnoTranscripcion>>
    val reporte: StateFlow<ReportePrehospitalario>

    /** Conecta y arranca la conversacion; no vuelve hasta que la sesion
     * termina de verdad (se reconecta sola si se corta -- ver GeminiLiveEngine). */
    suspend fun iniciar(contexto: ContextoReporte)

    /** Cierre limpio: sale de la pantalla o el usuario cancela. */
    suspend fun detener()

    /** Edicion manual desde la pantalla (el paramedico corrige un campo a mano). */
    fun editarCampo(campo: CampoReporte, valor: String)

    /** Carga un borrador guardado (Room) como estado inicial del reporte, para
     * que [iniciar] siga desde ahi en vez de empezar de cero. */
    fun restaurar(borrador: ReportePrehospitalario)
}

/** Estado con el que arranca una sesion: conserva lo ya llenado (borrador o
 * sesion anterior sin terminar) y solo toma hospital/ETA del contexto. Si el
 * reporte anterior ya se finalizo, empieza uno nuevo. */
fun ReportePrehospitalario.paraNuevaSesion(contexto: ContextoReporte): ReportePrehospitalario =
    if (finalizado) {
        ReportePrehospitalario(contexto.hospitalDestino, contexto.etaMinutos)
    } else {
        copy(hospitalDestino = contexto.hospitalDestino, etaMinutos = contexto.etaMinutos)
    }

/**
 * Motor nulo para @Preview y tests: nunca conecta nada, siempre termina en
 * error. La app real recibe [VoiceReportEngine] desde MainActivity (ver
 * App(crearMotorVoz = ...)); este es solo el valor por defecto de ese
 * parametro, para que :shared no dependa de Firebase (Android-only).
 */
class VoiceReportEngineNulo : VoiceReportEngine {
    private val _estadoSesion = MutableStateFlow<EstadoSesionVoz>(EstadoSesionVoz.Inactiva)
    override val estadoSesion: StateFlow<EstadoSesionVoz> = _estadoSesion.asStateFlow()

    private val _transcripcion = MutableStateFlow<List<TurnoTranscripcion>>(emptyList())
    override val transcripcion: StateFlow<List<TurnoTranscripcion>> = _transcripcion.asStateFlow()

    private val _reporte = MutableStateFlow(ReportePrehospitalario())
    override val reporte: StateFlow<ReportePrehospitalario> = _reporte.asStateFlow()

    override suspend fun iniciar(contexto: ContextoReporte) {
        _reporte.update { it.paraNuevaSesion(contexto) }
        _estadoSesion.value = EstadoSesionVoz.Error("Motor de voz no configurado")
    }

    override fun restaurar(borrador: ReportePrehospitalario) {
        _reporte.value = borrador
    }

    override suspend fun detener() {
        _estadoSesion.value = EstadoSesionVoz.Inactiva
    }

    override fun editarCampo(campo: CampoReporte, valor: String) {
        _reporte.update { it.conValor(campo, valor) }
    }
}
