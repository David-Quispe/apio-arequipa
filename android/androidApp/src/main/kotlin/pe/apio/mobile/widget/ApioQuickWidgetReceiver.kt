package pe.apio.mobile.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Puente entre el AppWidgetManager de Android y el Composable de Glance
 * (ver ApioQuickWidget). Al agregar el primer widget "APIO Rapido" a la
 * pantalla de inicio, programa el worker periodico que refresca el trafico
 * del corredor piloto (ver ApioTraficoWidgetWorker).
 */
class ApioQuickWidgetReceiver : GlanceAppWidgetReceiver() {

    override val glanceAppWidget: GlanceAppWidget = ApioQuickWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ApioTraficoWidgetWorker.programar(context)
    }
}
