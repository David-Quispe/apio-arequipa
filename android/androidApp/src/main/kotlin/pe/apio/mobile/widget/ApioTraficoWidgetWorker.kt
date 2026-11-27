package pe.apio.mobile.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import pe.apio.mobile.modelo.AvenidaTrafico
import pe.apio.mobile.red.RetrofitApioApi
import java.util.concurrent.TimeUnit

// Backend desplegado en Azure (mismo que MainActivity.kt y App.kt). El
// worker corre fuera de la Activity, asi que necesita su propia constante.
private const val API_BASE_URL = "https://apio-arequipa.duckdns.org/api"

private const val NOMBRE_WORK_TRAFICO = "apio_widget_trafico_corredor_piloto"

// Las 8 avenidas del corredor piloto original Cono Norte -> Cercado (ver
// backend/app/services/traffic.py, PUNTOS_AVENIDAS: estas son las primeras
// 8, antes de ampliar el area piloto a toda Arequipa).
private val AVENIDAS_CORREDOR_PILOTO = setOf(
    "Av. Ejercito",
    "Puente Grau",
    "Av. Bolognesi",
    "Av. Dolores",
    "Av. Alcides Carrion",
    "Av. Goyeneche",
    "Peral",
    "El Filtro",
)

private fun severidad(nivel: String): Int = when (nivel) {
    "alta" -> 3
    "media" -> 2
    "baja" -> 1
    else -> 0
}

/** El peor nivel entre las avenidas del corredor piloto (si ninguna vino en
 * la respuesta, el peor de todas las avenidas monitoreadas como respaldo). */
internal fun nivelCorredorPiloto(avenidas: List<AvenidaTrafico>): String {
    val delCorredor = avenidas.filter { it.avenida in AVENIDAS_CORREDOR_PILOTO }
    val base = delCorredor.ifEmpty { avenidas }
    return base.maxByOrNull { severidad(it.nivel) }?.nivel ?: "desconocido"
}

/**
 * Worker periodico (minimo 30 min, ver CoreExercise del Lab 14) que consulta
 * el trafico en vivo (TomTom, via el backend) y guarda el nivel del corredor
 * piloto para que el widget lo lea sin tener que llamar a la red cada vez
 * que Android lo redibuja (ver ApioWidgetRepository). Si falla por falta de
 * red, deja el ultimo valor cacheado -- el widget nunca se cae por esto.
 */
class ApioTraficoWidgetWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val api = RetrofitApioApi(API_BASE_URL)
        try {
            val avenidas = api.obtenerTrafico().avenidas
            val nivel = nivelCorredorPiloto(avenidas)
            applicationContext.getSharedPreferences(PREFS_WIDGET, Context.MODE_PRIVATE)
                .edit()
                .putString(CLAVE_TRAFICO_NIVEL, nivel)
                .apply()
        } catch (_: Exception) {
            // sin red o backend caido: se queda el ultimo nivel cacheado
        } finally {
            api.cerrar()
        }

        try {
            ApioQuickWidget().updateAll(applicationContext)
        } catch (_: Exception) {
            // best-effort: si no hay widgets agregados no hay nada que actualizar
        }
        return Result.success()
    }

    companion object {
        /** Programa el refresco periodico una sola vez (KEEP no lo duplica
         * si ya estaba programado, por ejemplo tras reiniciar el telefono). */
        fun programar(context: Context) {
            val pedido = PeriodicWorkRequestBuilder<ApioTraficoWidgetWorker>(30, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                NOMBRE_WORK_TRAFICO,
                ExistingPeriodicWorkPolicy.KEEP,
                pedido,
            )
        }
    }
}
