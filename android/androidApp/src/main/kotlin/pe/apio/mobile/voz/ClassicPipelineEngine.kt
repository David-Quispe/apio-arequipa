package pe.apio.mobile.voz

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Opcion B del plan (Fase 3, todavia no implementada): SpeechRecognizer
 * (es-PE) -> texto -> Gemini en modo texto con function calling -> actualiza
 * el mismo [ReportePrehospitalario] -> TextToSpeech dice la siguiente
 * pregunta. Queda como placeholder detras de la misma interfaz que
 * [GeminiLiveEngine] para poder cambiar entre ambas con un switch de
 * configuracion en MainActivity, sin tocar el ViewModel ni la UI.
 *
 * TODO(Fase 3): reemplazar este cuerpo por el pipeline clasico cuando se
 * confirme que la Live API no alcanza (preview, cuota, o sin Firebase
 * configurado).
 */
class ClassicPipelineEngine : VoiceReportEngine {

    private val _estadoSesion = MutableStateFlow<EstadoSesionVoz>(EstadoSesionVoz.Inactiva)
    override val estadoSesion: StateFlow<EstadoSesionVoz> = _estadoSesion.asStateFlow()

    private val _transcripcion = MutableStateFlow<List<TurnoTranscripcion>>(emptyList())
    override val transcripcion: StateFlow<List<TurnoTranscripcion>> = _transcripcion.asStateFlow()

    private val _reporte = MutableStateFlow(ReportePrehospitalario())
    override val reporte: StateFlow<ReportePrehospitalario> = _reporte.asStateFlow()

    override suspend fun iniciar(contexto: ContextoReporte) {
        _reporte.update { it.paraNuevaSesion(contexto) }
        _estadoSesion.value = EstadoSesionVoz.Error(
            "El pipeline clasico (Fase 3) todavia no esta implementado.",
        )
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
