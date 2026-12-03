package pe.apio.mobile.datos

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Puerto de preferencias de la app que implementa cada plataforma (en
 * Android, con DataStore -- ver androidApp/.../datos/DataStorePreferenciasMapa.kt).
 * Cubre el mapa/tráfico (Fase 1) y los ajustes del rediseño (pantalla
 * Configuración): mapa 3D, reporte de voz, voz del asistente y los avisos
 * de privilegios legales. Los defaults son los que tenía cada feature antes
 * de poder configurarse (tráfico apagado, 3D apagado, voz prendida, avisos
 * prendidos).
 */
interface PreferenciasMapa {
    val traficoActivo: Flow<Boolean>
    suspend fun guardarTraficoActivo(activo: Boolean)

    /** Cámara inclinada (pitch) en modo planificación, no solo en navegación. */
    val mapa3DActivo: Flow<Boolean>
    suspend fun guardarMapa3DActivo(activo: Boolean)

    /** Mostrar en el mapa los centros de salud sin emergencia (puestos/I-1 a I-4). */
    val verTodosLosCentros: Flow<Boolean>
    suspend fun guardarVerTodosLosCentros(activo: Boolean)

    /** Reporte prehospitalario por voz habilitado (botón de micrófono). */
    val reporteVozActivo: Flow<Boolean>
    suspend fun guardarReporteVozActivo(activo: Boolean)

    /** Voz del asistente (TTS) para los avisos del modo conducción. */
    val vozAsistenteActivo: Flow<Boolean>
    suspend fun guardarVozAsistenteActivo(activo: Boolean)

    /** Voz prebuilt de Gemini Live para el reporte por voz (ver VocesDisponibles). */
    val vozReporteId: Flow<String>
    suspend fun guardarVozReporteId(id: String)

    // ---- Privilegios legales: estos tres solo se persisten y, los dos
    // primeros, filtran los chips de privilegio ya calculados por el
    // backend (ver conExcepciones en pe.apio.mobile.ui.PanelInfo). No hay
    // sirena fisica que sincronizar todavia: ese toggle queda guardado sin
    // ningun efecto real -- ver informe final de la Fase de UI.
    val avisoContraflujo: Flow<Boolean>
    suspend fun guardarAvisoContraflujo(activo: Boolean)
    val avisoCruceRojo: Flow<Boolean>
    suspend fun guardarAvisoCruceRojo(activo: Boolean)
    val sirenaSincronizada: Flow<Boolean>
    suspend fun guardarSirenaSincronizada(activo: Boolean)

    /** Ahorro de datos: persistido, sin efecto real todavia (ver informe final). */
    val ahorroDatos: Flow<Boolean>
    suspend fun guardarAhorroDatos(activo: Boolean)

    /** Hospital de la ruta activa (null = sin ruta). Permite retomar el
     * traslado si Android cierra la app a mitad de camino; la ruta en si se
     * lee del cache de Room (ver ApioRepository.obtenerRutaGuardada). */
    val destinoActivo: Flow<String?>
    suspend fun guardarDestinoActivo(nombre: String?)

    /** El paramedico ya entro alguna vez: la app abre directo en el mapa sin
     * pasar por el login (se olvida con "Cambiar de rol" en Perfil). */
    val paramedicoRecordado: Flow<Boolean>
    suspend fun guardarParamedicoRecordado(recordado: Boolean)
}

/** Implementacion en memoria para tests y @Preview: no persiste entre
 * aperturas de la app. La real vive en androidApp con DataStore. */
class PreferenciasMapaEnMemoria : PreferenciasMapa {
    private fun flag(valorInicial: Boolean) = MutableStateFlow(valorInicial)

    private val estadoTrafico = flag(false)
    override val traficoActivo: Flow<Boolean> = estadoTrafico.asStateFlow()
    override suspend fun guardarTraficoActivo(activo: Boolean) { estadoTrafico.value = activo }

    private val estadoMapa3D = flag(false)
    override val mapa3DActivo: Flow<Boolean> = estadoMapa3D.asStateFlow()
    override suspend fun guardarMapa3DActivo(activo: Boolean) { estadoMapa3D.value = activo }

    private val estadoTodosLosCentros = flag(false)
    override val verTodosLosCentros: Flow<Boolean> = estadoTodosLosCentros.asStateFlow()
    override suspend fun guardarVerTodosLosCentros(activo: Boolean) { estadoTodosLosCentros.value = activo }

    private val estadoReporteVoz = flag(true)
    override val reporteVozActivo: Flow<Boolean> = estadoReporteVoz.asStateFlow()
    override suspend fun guardarReporteVozActivo(activo: Boolean) { estadoReporteVoz.value = activo }

    private val estadoVozAsistente = flag(true)
    override val vozAsistenteActivo: Flow<Boolean> = estadoVozAsistente.asStateFlow()
    override suspend fun guardarVozAsistenteActivo(activo: Boolean) { estadoVozAsistente.value = activo }

    private val estadoVozReporteId = MutableStateFlow(pe.apio.mobile.voz.VocesDisponibles.PORDEFECTO)
    override val vozReporteId: Flow<String> = estadoVozReporteId.asStateFlow()
    override suspend fun guardarVozReporteId(id: String) { estadoVozReporteId.value = id }

    private val estadoAvisoContraflujo = flag(true)
    override val avisoContraflujo: Flow<Boolean> = estadoAvisoContraflujo.asStateFlow()
    override suspend fun guardarAvisoContraflujo(activo: Boolean) { estadoAvisoContraflujo.value = activo }

    private val estadoAvisoCruceRojo = flag(true)
    override val avisoCruceRojo: Flow<Boolean> = estadoAvisoCruceRojo.asStateFlow()
    override suspend fun guardarAvisoCruceRojo(activo: Boolean) { estadoAvisoCruceRojo.value = activo }

    private val estadoSirena = flag(false)
    override val sirenaSincronizada: Flow<Boolean> = estadoSirena.asStateFlow()
    override suspend fun guardarSirenaSincronizada(activo: Boolean) { estadoSirena.value = activo }

    private val estadoAhorroDatos = flag(false)
    override val ahorroDatos: Flow<Boolean> = estadoAhorroDatos.asStateFlow()
    override suspend fun guardarAhorroDatos(activo: Boolean) { estadoAhorroDatos.value = activo }

    private val estadoDestinoActivo = MutableStateFlow<String?>(null)
    override val destinoActivo: Flow<String?> = estadoDestinoActivo.asStateFlow()
    override suspend fun guardarDestinoActivo(nombre: String?) { estadoDestinoActivo.value = nombre }

    private val estadoParamedicoRecordado = flag(false)
    override val paramedicoRecordado: Flow<Boolean> = estadoParamedicoRecordado.asStateFlow()
    override suspend fun guardarParamedicoRecordado(recordado: Boolean) { estadoParamedicoRecordado.value = recordado }
}
