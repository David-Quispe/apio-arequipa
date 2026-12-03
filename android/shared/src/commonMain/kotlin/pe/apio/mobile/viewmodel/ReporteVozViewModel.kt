package pe.apio.mobile.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.voz.CampoReporte
import pe.apio.mobile.voz.ContextoReporte
import pe.apio.mobile.voz.EstadoSesionVoz
import pe.apio.mobile.voz.ReportePrehospitalario
import pe.apio.mobile.voz.TurnoTranscripcion
import pe.apio.mobile.voz.VoiceReportEngine

data class ReporteVozUiState(
    val estadoSesion: EstadoSesionVoz = EstadoSesionVoz.Inactiva,
    val transcripcion: List<TurnoTranscripcion> = emptyList(),
    val reporte: ReportePrehospitalario = ReportePrehospitalario(),
    val permisoMicrofono: Boolean = false,
    val envioPendiente: Boolean = false,
    val envioFallo: Boolean = false,
    val envioOk: Boolean = false,
)

/**
 * ViewModel de la pantalla de reporte de voz (Fase 2). No sabe si el motor
 * de abajo es Gemini Live o el pipeline clasico (Fase 3): solo conoce
 * [VoiceReportEngine]. Guarda un borrador en Room en cada cambio del
 * reporte y, al finalizar, intenta enviarlo al backend (el endpoint todavia
 * es un TODO -- ver [ApioRepository.enviarReporte]).
 */
class ReporteVozViewModel(
    private val repositorio: ApioRepository,
    private val motor: VoiceReportEngine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReporteVozUiState())
    val uiState: StateFlow<ReporteVozUiState> = _uiState.asStateFlow()

    private var sesionJob: Job? = null
    private var yaEnviado = false

    /** Carga del borrador de Room. Va antes de observar [VoiceReportEngine.reporte]:
     * si no, la primera emision del motor (reporte vacio) se guardaba encima del
     * borrador antes de leerlo. [iniciarSesion] tambien la espera, para que el
     * motor arranque con el borrador y no con un reporte vacio. */
    private val restauracion: Job = viewModelScope.launch {
        try {
            repositorio.obtenerBorradorReporte()?.let { borrador -> motor.restaurar(borrador) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    init {
        viewModelScope.launch {
            motor.estadoSesion.collect { estado -> _uiState.update { it.copy(estadoSesion = estado) } }
        }
        viewModelScope.launch {
            motor.transcripcion.collect { lista -> _uiState.update { it.copy(transcripcion = lista) } }
        }
        viewModelScope.launch {
            restauracion.join()
            motor.reporte.collect { reporte ->
                _uiState.update { it.copy(reporte = reporte) }
                guardarBorrador(reporte)
                if (reporte.finalizado && !yaEnviado) {
                    yaEnviado = true
                    intentarEnviar(reporte)
                }
            }
        }
    }

    fun permisoMicrofonoCambio(concedido: Boolean) {
        _uiState.update { it.copy(permisoMicrofono = concedido) }
    }

    /** Arranca (o reintenta) la sesion de voz. No hace nada si ya hay una activa. */
    fun iniciarSesion(contexto: ContextoReporte) {
        if (sesionJob?.isActive == true) return
        yaEnviado = false
        _uiState.update { it.copy(envioFallo = false) }
        sesionJob = viewModelScope.launch {
            try {
                restauracion.join()
                motor.iniciar(contexto)
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    /** Edicion manual de un campo desde la pantalla (el motor sigue siendo
     * la unica fuente de verdad del reporte, para que no se pise con la IA). */
    fun editarCampo(campo: CampoReporte, valor: String) {
        motor.editarCampo(campo, valor)
    }

    /** Boton "Enviar" de la pantalla: manda lo que haya llenado (a mano o por
     * voz) sin esperar a que la IA llame a finalizar_reporte. Antes ese boton
     * solo cerraba la pantalla y el paramedico creia que se habia enviado. */
    fun enviar() {
        if (_uiState.value.envioPendiente) return
        yaEnviado = true
        intentarEnviar(_uiState.value.reporte)
    }

    /** Boton "Pausar": corta la conversacion pero deja la pantalla abierta y
     * el borrador intacto; "Micrófono" la retoma desde lo ya llenado. */
    fun pausar() {
        sesionJob?.cancel()
        viewModelScope.launch {
            try {
                motor.detener()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    /** Cierre limpio: sale de la pantalla o el usuario cancela a mano. */
    fun salir() {
        sesionJob?.cancel()
        viewModelScope.launch {
            try {
                motor.detener()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
        }
    }

    private suspend fun guardarBorrador(reporte: ReportePrehospitalario) {
        try {
            repositorio.guardarBorradorReporte(reporte)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // best-effort: un fallo del borrador no debe tumbar la sesion de voz
        }
    }

    private fun intentarEnviar(reporte: ReportePrehospitalario) {
        viewModelScope.launch {
            _uiState.update { it.copy(envioPendiente = true, envioOk = false) }
            try {
                repositorio.enviarReporte(reporte)
                _uiState.update { it.copy(envioPendiente = false, envioFallo = false, envioOk = true) }
                repositorio.borrarBorradorReporte()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // TODO(backend): POST /api/reportes no existe todavia (ver
                // CLAUDE.md -- esta entrega de Android no toca el backend).
                // El borrador ya quedo en Room; se reintentara cuando el
                // endpoint exista.
                _uiState.update { it.copy(envioPendiente = false, envioFallo = true) }
            }
        }
    }

    override fun onCleared() {
        sesionJob?.cancel()
    }
}
