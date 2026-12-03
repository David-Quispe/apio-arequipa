package pe.apio.mobile.mapa

import pe.apio.mobile.modelo.LatLon
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ManiobrasTest {

    private val inicio = LatLon(-16.40, -71.54)
    private val mLat = 110_540.0
    private val mLon = 111_320.0 * cos(inicio.lat * PI / 180)

    /** Punto a [norteM] metros al norte y [esteM] al este de [inicio]. */
    private fun p(norteM: Double, esteM: Double) = LatLon(inicio.lat + norteM / mLat, inicio.lon + esteM / mLon)

    /** Tramo recto con un punto cada 10 m (como una geometria real). */
    private fun tramo(desde: Pair<Double, Double>, hasta: Pair<Double, Double>): List<LatLon> {
        val pasos = 20
        return (0..pasos).map { k ->
            val t = k.toDouble() / pasos
            p(desde.first + (hasta.first - desde.first) * t, desde.second + (hasta.second - desde.second) * t)
        }
    }

    @Test
    fun ruta_en_L_hacia_el_este_es_giro_a_la_derecha() {
        val ruta = tramo(0.0 to 0.0, 200.0 to 0.0) + tramo(200.0 to 0.0, 200.0 to 200.0).drop(1)
        val maniobras = calcularManiobras(ruta)

        assertEquals(listOf(TipoManiobra.DERECHA, TipoManiobra.LLEGADA), maniobras.map { it.tipo })
        assertEquals(200.0, maniobras.first().distanciaDesdeInicioM, 1.0)
    }

    @Test
    fun ruta_en_L_hacia_el_oeste_es_giro_a_la_izquierda() {
        val ruta = tramo(0.0 to 0.0, 200.0 to 0.0) + tramo(200.0 to 0.0, 200.0 to -200.0).drop(1)
        assertEquals(TipoManiobra.IZQUIERDA, calcularManiobras(ruta).first().tipo)
    }

    @Test
    fun una_curva_de_muchos_puntos_es_un_solo_giro() {
        // cuarto de circulo de 30 m de radio dibujado con 12 puntos
        val curva = (0..12).map { k ->
            val a = PI / 2 * k / 12
            p(200.0 + 30 * sin(a), 30 - 30 * cos(a))
        }
        val ruta = tramo(0.0 to 0.0, 200.0 to 0.0) + curva.drop(1) + tramo(230.0 to 30.0, 230.0 to 230.0).drop(1)
        val giros = calcularManiobras(ruta).filter { it.tipo != TipoManiobra.LLEGADA }

        assertEquals(1, giros.size)
        assertTrue(giros.first().tipo == TipoManiobra.DERECHA || giros.first().tipo == TipoManiobra.LIGERO_DERECHA)
    }

    @Test
    fun una_recta_solo_tiene_la_llegada() {
        val maniobras = calcularManiobras(tramo(0.0 to 0.0, 500.0 to 0.0))
        assertEquals(listOf(TipoManiobra.LLEGADA), maniobras.map { it.tipo })
    }

    @Test
    fun la_proxima_maniobra_mide_lo_que_falta_sobre_la_ruta() {
        val ruta = tramo(0.0 to 0.0, 200.0 to 0.0) + tramo(200.0 to 0.0, 200.0 to 200.0).drop(1)
        val maniobras = calcularManiobras(ruta)

        val antes = proximaManiobra(ruta, maniobras, p(50.0, 2.0))!!
        assertEquals(TipoManiobra.DERECHA, antes.tipo)
        assertEquals(150.0, antes.distanciaM, 2.0)

        // pasada la esquina, lo que sigue es la llegada
        val despues = proximaManiobra(ruta, maniobras, p(200.0, 50.0))!!
        assertEquals(TipoManiobra.LLEGADA, despues.tipo)
        assertEquals(150.0, despues.distanciaM, 2.0)
    }

    @Test
    fun las_distancias_se_redondean_como_un_navegador() {
        assertEquals("350 m", textoDistanciaManiobra(342.0))
        assertEquals("80 m", textoDistanciaManiobra(77.0))
        assertEquals("10 m", textoDistanciaManiobra(2.0))
        assertEquals("1.2 km", textoDistanciaManiobra(1234.0))
    }
}
