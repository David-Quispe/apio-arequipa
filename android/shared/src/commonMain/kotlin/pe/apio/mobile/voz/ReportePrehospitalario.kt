package pe.apio.mobile.voz

/**
 * Campos que el formulario prehospitalario completa por voz (Fase 2). La
 * [clave] es el nombre exacto que usa la IA en los function calls
 * (actualizar_campo / marcar_campo_pendiente) -- ver GeminiLiveEngine en
 * androidApp. Hospital destino y ETA no estan aca: se copian de la ruta
 * activa al empezar la sesion, nunca se le preguntan al paramedico (ver
 * ContextoReporte en VoiceReportEngine.kt).
 */
enum class CampoReporte(val clave: String, val etiqueta: String) {
    EDAD_APROXIMADA("edad_aproximada", "Edad aproximada"),
    SEXO("sexo", "Sexo"),
    MOTIVO_EMERGENCIA("motivo_emergencia", "Motivo de la emergencia"),
    NIVEL_CONSCIENCIA("nivel_consciencia", "Nivel de consciencia (AVPU)"),
    FRECUENCIA_CARDIACA("frecuencia_cardiaca", "Frecuencia cardiaca"),
    PRESION_ARTERIAL("presion_arterial", "Presion arterial"),
    SPO2("spo2", "SpO2"),
    FRECUENCIA_RESPIRATORIA("frecuencia_respiratoria", "Frecuencia respiratoria"),
    TEMPERATURA("temperatura", "Temperatura"),
    ALERGIAS("alergias", "Alergias"),
    MEDICACION_ACTUAL("medicacion_actual", "Medicacion actual"),
    ANTECEDENTES("antecedentes", "Antecedentes"),
    INTERVENCIONES_REALIZADAS("intervenciones_realizadas", "Intervenciones realizadas"),
    HORA_INICIO("hora_inicio", "Hora de inicio"),
    ;

    companion object {
        fun porClave(clave: String): CampoReporte? = entries.find { it.clave == clave }
    }
}

/**
 * Formulario prehospitalario que se va llenando por voz durante el
 * traslado (ver [VoiceReportEngine]). Cada campo tambien se puede editar a
 * mano en la pantalla; [camposPendientes] son los que la IA no pudo obtener
 * (marcar_campo_pendiente).
 *
 * [hospitalDestino] y [etaMinutos] salen de la ruta activa, no del paramedico.
 */
data class ReportePrehospitalario(
    val hospitalDestino: String = "",
    val etaMinutos: Int? = null,
    val valores: Map<CampoReporte, String> = emptyMap(),
    val camposPendientes: Set<CampoReporte> = emptySet(),
    val finalizado: Boolean = false,
) {
    fun valor(campo: CampoReporte): String = valores[campo] ?: ""

    /** Campos sin valor y que tampoco se marcaron como pendientes (la IA aun
     * tiene que preguntarlos). */
    fun faltantes(): List<CampoReporte> =
        CampoReporte.entries.filter { valor(it).isBlank() && it !in camposPendientes }

    fun conValor(campo: CampoReporte, valor: String): ReportePrehospitalario =
        copy(valores = valores + (campo to valor), camposPendientes = camposPendientes - campo)

    fun conPendiente(campo: CampoReporte): ReportePrehospitalario =
        copy(camposPendientes = camposPendientes + campo)
}
