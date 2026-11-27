package pe.apio.mobile.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import pe.apio.mobile.datos.room.ApioDatabase
import pe.apio.mobile.ui.colorNivelTrafico
import pe.apio.mobile.ui.formatearMinutos
import pe.apio.mobile.ui.nivelTraficoLegible

/** Nombre del archivo de SharedPreferences del widget y las claves que
 * comparten [ApioTraficoWidgetWorker] (quien escribe el nivel) y
 * [ApioWidgetRepository] (quien lo lee para dibujar el widget). */
internal const val PREFS_WIDGET = "apio_widget_prefs"
internal const val CLAVE_TRAFICO_NIVEL = "trafico_corredor_piloto_nivel"

/** Una fila lista para mostrar en el widget: ya con el ETA formateado (no
 * segundos crudos) para no repetir ese formato en cada Text del Composable. */
data class RutaWidgetItem(val destino: String, val etaTexto: String)

data class TraficoWidgetEstado(val etiqueta: String, val color: Color)

data class ApioWidgetData(
    val ultimaRuta: RutaWidgetItem?,
    val ultimasRutas: List<RutaWidgetItem>,
    val trafico: TraficoWidgetEstado,
)

private const val LIMITE_RUTAS_WIDGET = 3

/**
 * Datos que necesita el widget "APIO Rapido", leidos directamente de Room
 * (tabla "traslados", la misma que llena cada ruta calculada -- ver
 * RoomRutaCacheStore.registrarTraslado) y del nivel de trafico cacheado por
 * el worker periodico. No depende de ningun ViewModel: Glance no tiene
 * Activity ni ciclo de vida de Compose normal, asi que lee la fuente de
 * datos de una sola vez cada vez que se dibuja (ver ApioQuickWidget.provideGlance).
 */
class ApioWidgetRepository(private val context: Context) {

    suspend fun obtenerDatos(): ApioWidgetData {
        val traslados = try {
            ApioDatabase.obtener(context).trasladoDao().obtenerRecientes(LIMITE_RUTAS_WIDGET)
        } catch (_: Exception) {
            emptyList()
        }
        val items = traslados.map {
            RutaWidgetItem(destino = it.destino, etaTexto = formatearMinutos(it.tiempoSConTrafico))
        }
        return ApioWidgetData(
            ultimaRuta = items.firstOrNull(),
            ultimasRutas = items,
            trafico = leerTraficoCacheado(),
        )
    }

    private fun leerTraficoCacheado(): TraficoWidgetEstado {
        val nivel = context.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
            .getString(CLAVE_TRAFICO_NIVEL, null)
            ?: "desconocido"
        return TraficoWidgetEstado(etiqueta = nivelTraficoLegible(nivel), color = colorNivelTrafico(nivel))
    }
}
