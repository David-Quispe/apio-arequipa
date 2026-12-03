package pe.apio.mobile.voz

/**
 * Campos que el formulario prehospitalario completa por voz (Fase 2). La
 * [clave] es el nombre exacto que usa la IA en los function calls
 * (actualizar_campo / marcar_campo_pendiente) -- ver GeminiLiveEngine en
 * androidApp. Hospital destino y ETA no estan aca: se copian de la ruta
 * activa al empezar la sesion, nunca se le preguntan al paramedico (ver
 * ContextoReporte en VoiceReportEngine.kt).
 */
enum class CampoReporte(
    val clave: String,
    val etiqueta: String,
    /** Que va en el campo, con ejemplos: se le pasa a la IA para que sepa
     * donde guardar lo que cuenta el paramedico con sus propias palabras. */
    val descripcion: String,
) {
    EDAD_APROXIMADA("edad_aproximada", "Edad aproximada", "edad del paciente, aunque sea aproximada (\"unos 40\", \"adulto mayor\")"),
    SEXO("sexo", "Sexo", "masculino o femenino"),
    MOTIVO_EMERGENCIA(
        "motivo_emergencia",
        "Motivo de la emergencia",
        "que le paso al paciente, en sus palabras: accidente, caida, corte o amputacion de un dedo, dolor de pecho, quemadura, convulsion, etc.",
    ),
    NIVEL_CONSCIENCIA("nivel_consciencia", "Nivel de consciencia (AVPU)", "alerta, responde a voz, responde a dolor o inconsciente"),
    FRECUENCIA_CARDIACA("frecuencia_cardiaca", "Frecuencia cardíaca", "pulso en latidos por minuto (\"110\")"),
    PRESION_ARTERIAL("presion_arterial", "Presión arterial", "presion sistolica/diastolica (\"120/80\")"),
    SPO2("spo2", "SpO2", "saturacion de oxigeno en porcentaje (\"95%\")"),
    FRECUENCIA_RESPIRATORIA("frecuencia_respiratoria", "Frecuencia respiratoria", "respiraciones por minuto (\"18\")"),
    TEMPERATURA("temperatura", "Temperatura", "temperatura en grados (\"36.5\")"),
    ALERGIAS("alergias", "Alergias", "alergias conocidas, o \"ninguna\""),
    MEDICACION_ACTUAL("medicacion_actual", "Medicación actual", "medicamentos que toma, o \"ninguno\""),
    ANTECEDENTES("antecedentes", "Antecedentes", "enfermedades previas (diabetes, hipertension...), o \"ninguno\""),
    INTERVENCIONES_REALIZADAS(
        "intervenciones_realizadas",
        "Intervenciones realizadas",
        "lo que hizo el equipo: vendaje, torniquete, oxigeno, via endovenosa, inmovilizacion, etc.",
    ),
    HORA_INICIO("hora_inicio", "Hora de inicio", "a que hora empezo la emergencia (\"hace 20 minutos\", \"10:30\")"),
    ;

    companion object {
        /** Busqueda exacta: la usa la cache de Room, que guarda la [clave] tal cual. */
        fun porClave(clave: String): CampoReporte? = entries.find { it.clave == clave }

        /**
         * Busqueda tolerante para lo que manda la IA: acepta la [clave] exacta,
         * la [etiqueta] ("Motivo de la emergencia"), mayusculas, tildes, espacios
         * en vez de guiones bajos, o solo el comienzo ("motivo"). Asi un nombre
         * de campo un poco distinto no hace que se pierda el dato.
         */
        fun interpretar(texto: String): CampoReporte? {
            val buscado = normalizar(texto)
            if (buscado.isEmpty()) return null
            entries.find { normalizar(it.clave) == buscado || normalizar(it.etiqueta) == buscado }?.let { return it }
            val candidatos = entries.filter {
                normalizar(it.clave).startsWith(buscado) || buscado.startsWith(normalizar(it.clave))
            }
            return candidatos.singleOrNull()
        }

        private fun normalizar(texto: String): String = texto.lowercase()
            .replace('á', 'a').replace('é', 'e').replace('í', 'i').replace('ó', 'o').replace('ú', 'u')
            .replace(Regex("\\(.*?\\)"), "")
            .replace(Regex("\\b(de|la|el|del)\\b"), " ")
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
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
