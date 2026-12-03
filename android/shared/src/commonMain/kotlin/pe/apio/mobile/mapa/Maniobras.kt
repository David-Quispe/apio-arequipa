package pe.apio.mobile.mapa

import pe.apio.mobile.modelo.LatLon
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

/*
 * Indicaciones de giro calculadas en el celular. El backend (/api/route)
 * solo devuelve la geometria de la ruta, sin instrucciones, y para esta
 * entrega no se toca: los giros se sacan de la forma de la linea, mirando
 * cuanto cambia el rumbo en cada vertice. No hay nombres de calles (la
 * geometria no los trae), solo el sentido del giro y la distancia.
 */

/** Sentido del giro. [LLEGADA] es el final de la ruta (el hospital). */
enum class TipoManiobra {
    LIGERO_IZQUIERDA, IZQUIERDA, CERRADO_IZQUIERDA,
    LIGERO_DERECHA, DERECHA, CERRADO_DERECHA,
    RETORNO, LLEGADA,
}

/** Un giro sobre la ruta: donde esta ([punto]) y a cuantos metros del
 * inicio de la ruta, medidos sobre la linea ([distanciaDesdeInicioM]). */
data class Maniobra(val tipo: TipoManiobra, val punto: LatLon, val distanciaDesdeInicioM: Double)

/** Lo que muestra el modo conduccion: el proximo giro, cuanto falta y
 * donde esta (para no repetir el aviso de voz del mismo giro). */
data class ProximaManiobra(val tipo: TipoManiobra, val distanciaM: Double, val punto: LatLon)

// Para medir el rumbo de entrada y salida de un vertice se mira esta
// distancia hacia atras y hacia adelante: asi una curva dibujada con muchos
// puntos chicos cuenta como un solo giro, y el temblor de la geometria no.
private const val VENTANA_RUMBO_M = 20.0

// Cambios de rumbo menores a esto son la calle que dobla un poco, no un giro.
private const val GIRO_MINIMO_GRADOS = 35f

// Dos giros detectados mas cerca que esto son el mismo (se queda el mas fuerte).
private const val UNIR_GIROS_M = 30.0

/** Distancias acumuladas sobre la ruta: [i] = metros de ruta[0] a ruta[i]. */
private fun acumuladas(ruta: List<LatLon>): DoubleArray {
    val d = DoubleArray(ruta.size)
    for (i in 1 until ruta.size) d[i] = d[i - 1] + metros(ruta[i - 1], ruta[i])
    return d
}

/** Distancia en metros en un plano local (de sobra para una ciudad). */
internal fun metros(a: LatLon, b: LatLon): Double {
    val radLat = (a.lat + b.lat) / 2 * PI / 180
    val dx = (b.lon - a.lon) * 111_320.0 * cos(radLat)
    val dy = (b.lat - a.lat) * 110_540.0
    return sqrt(dx * dx + dy * dy)
}

/** El punto de la ruta que esta [objetivoM] metros desde el inicio. */
private fun puntoA(ruta: List<LatLon>, acum: DoubleArray, objetivoM: Double): LatLon {
    if (objetivoM <= 0.0) return ruta.first()
    if (objetivoM >= acum.last()) return ruta.last()
    var i = 1
    while (acum[i] < objetivoM) i++
    val tramo = acum[i] - acum[i - 1]
    val t = if (tramo == 0.0) 0.0 else (objetivoM - acum[i - 1]) / tramo
    val a = ruta[i - 1]
    val b = ruta[i]
    return LatLon(a.lat + (b.lat - a.lat) * t, a.lon + (b.lon - a.lon) * t)
}

/** Diferencia de rumbo con signo en (-180, 180]: positivo = a la derecha. */
private fun deltaRumbo(entrada: Float, salida: Float): Float {
    var d = normalizarRumbo(salida - entrada)
    if (d > 180f) d -= 360f
    return d
}

private fun clasificar(delta: Float): TipoManiobra {
    val grados = abs(delta)
    val derecha = delta > 0
    return when {
        grados >= 165f -> TipoManiobra.RETORNO
        grados >= 120f -> if (derecha) TipoManiobra.CERRADO_DERECHA else TipoManiobra.CERRADO_IZQUIERDA
        grados >= 60f -> if (derecha) TipoManiobra.DERECHA else TipoManiobra.IZQUIERDA
        else -> if (derecha) TipoManiobra.LIGERO_DERECHA else TipoManiobra.LIGERO_IZQUIERDA
    }
}

/** Todos los giros de la ruta, en orden, mas la llegada al final. */
fun calcularManiobras(ruta: List<LatLon>): List<Maniobra> {
    if (ruta.size < 2) return emptyList()
    val acum = acumuladas(ruta)
    val total = acum.last()

    // candidatos: (indice del vertice, cambio de rumbo)
    val candidatos = mutableListOf<Pair<Int, Float>>()
    for (i in 1 until ruta.size - 1) {
        val antes = puntoA(ruta, acum, acum[i] - VENTANA_RUMBO_M)
        val despues = puntoA(ruta, acum, acum[i] + VENTANA_RUMBO_M)
        if (metros(antes, ruta[i]) < 1.0 || metros(ruta[i], despues) < 1.0) continue
        val delta = deltaRumbo(rumboEntre(antes, ruta[i]), rumboEntre(ruta[i], despues))
        if (abs(delta) >= GIRO_MINIMO_GRADOS) candidatos += i to delta
    }

    // varios vertices seguidos de la misma esquina -> uno solo, el mas cerrado
    val maniobras = mutableListOf<Maniobra>()
    var grupo = mutableListOf<Pair<Int, Float>>()
    fun cerrarGrupo() {
        val mejor = grupo.maxByOrNull { abs(it.second) } ?: return
        maniobras += Maniobra(clasificar(mejor.second), ruta[mejor.first], acum[mejor.first])
        grupo = mutableListOf()
    }
    for (c in candidatos) {
        val ultimo = grupo.lastOrNull()
        val mismoSentido = ultimo == null || (ultimo.second > 0) == (c.second > 0)
        if (ultimo != null && (acum[c.first] - acum[ultimo.first] > UNIR_GIROS_M || !mismoSentido)) cerrarGrupo()
        grupo += c
    }
    cerrarGrupo()

    maniobras += Maniobra(TipoManiobra.LLEGADA, ruta.last(), total)
    return maniobras
}

/**
 * El proximo giro desde [posicion] (la ambulancia, ya cerca de la ruta) y los
 * metros que faltan hasta el, medidos sobre la ruta. Un giro que se acaba de
 * pasar (menos de 5 m) ya no cuenta. null si la ruta no tiene tramos.
 */
fun proximaManiobra(ruta: List<LatLon>, maniobras: List<Maniobra>, posicion: LatLon): ProximaManiobra? {
    val proyeccion = proyectarEnRuta(ruta, posicion) ?: return null
    val acum = acumuladas(ruta)
    val recorrido = acum[proyeccion.segmento] + metros(ruta[proyeccion.segmento], proyeccion.punto)
    val siguiente = maniobras.firstOrNull { it.distanciaDesdeInicioM > recorrido + 5.0 }
        ?: maniobras.lastOrNull()
        ?: return null
    return ProximaManiobra(
        siguiente.tipo,
        (siguiente.distanciaDesdeInicioM - recorrido).coerceAtLeast(0.0),
        siguiente.punto,
    )
}

/** Texto de la indicacion, como la dice un copiloto. */
fun textoManiobra(tipo: TipoManiobra): String = when (tipo) {
    TipoManiobra.LIGERO_IZQUIERDA -> "Mantente a la izquierda"
    TipoManiobra.IZQUIERDA -> "Gira a la izquierda"
    TipoManiobra.CERRADO_IZQUIERDA -> "Gira cerrado a la izquierda"
    TipoManiobra.LIGERO_DERECHA -> "Mantente a la derecha"
    TipoManiobra.DERECHA -> "Gira a la derecha"
    TipoManiobra.CERRADO_DERECHA -> "Gira cerrado a la derecha"
    TipoManiobra.RETORNO -> "Da la vuelta en U"
    TipoManiobra.LLEGADA -> "Llegas al hospital"
}

/** "350 m", "1.2 km"; las distancias cortas se redondean de a 10 m, como
 * los navegadores, para que el numero no cambie a cada segundo. */
fun textoDistanciaManiobra(metros: Double): String = when {
    metros >= 1000 -> {
        val decimas = kotlin.math.round(metros / 100).toLong()
        "${decimas / 10}.${decimas % 10} km"
    }
    metros >= 100 -> "${(kotlin.math.round(metros / 50) * 50).toLong()} m"
    else -> "${(kotlin.math.round(metros / 10) * 10).toLong().coerceAtLeast(10)} m"
}
