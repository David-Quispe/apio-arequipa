package pe.apio.mobile.voz

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CampoReporteTest {

    @Test
    fun la_clave_exacta_se_reconoce() {
        assertEquals(CampoReporte.MOTIVO_EMERGENCIA, CampoReporte.interpretar("motivo_emergencia"))
        assertEquals(CampoReporte.SPO2, CampoReporte.interpretar("spo2"))
    }

    @Test
    fun el_nombre_en_espanol_tambien_sirve() {
        assertEquals(CampoReporte.MOTIVO_EMERGENCIA, CampoReporte.interpretar("Motivo de la emergencia"))
        assertEquals(CampoReporte.NIVEL_CONSCIENCIA, CampoReporte.interpretar("Nivel de consciencia (AVPU)"))
        assertEquals(CampoReporte.FRECUENCIA_CARDIACA, CampoReporte.interpretar("Frecuencia cardíaca"))
        assertEquals(CampoReporte.MEDICACION_ACTUAL, CampoReporte.interpretar("medicación actual"))
    }

    @Test
    fun espacios_y_mayusculas_no_importan() {
        assertEquals(CampoReporte.MOTIVO_EMERGENCIA, CampoReporte.interpretar(" MOTIVO EMERGENCIA "))
        assertEquals(CampoReporte.HORA_INICIO, CampoReporte.interpretar("hora-inicio"))
    }

    @Test
    fun un_comienzo_sin_ambiguedad_alcanza() {
        assertEquals(CampoReporte.MOTIVO_EMERGENCIA, CampoReporte.interpretar("motivo"))
        assertEquals(CampoReporte.ALERGIAS, CampoReporte.interpretar("alergia"))
    }

    @Test
    fun lo_ambiguo_o_inventado_no_se_adivina() {
        // "frecuencia" puede ser cardiaca o respiratoria
        assertNull(CampoReporte.interpretar("frecuencia"))
        assertNull(CampoReporte.interpretar("grupo_sanguineo"))
        assertNull(CampoReporte.interpretar(""))
    }

    @Test
    fun la_cache_sigue_usando_la_clave_exacta() {
        assertNull(CampoReporte.porClave("Motivo de la emergencia"))
        assertEquals(CampoReporte.MOTIVO_EMERGENCIA, CampoReporte.porClave("motivo_emergencia"))
    }
}
