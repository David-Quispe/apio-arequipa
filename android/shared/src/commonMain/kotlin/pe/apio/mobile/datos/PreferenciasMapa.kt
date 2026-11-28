package pe.apio.mobile.datos

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Puerto de preferencias del mapa que implementa cada plataforma (en
 * Android, con DataStore -- ver androidApp/.../datos/DataStorePreferenciasMapa.kt).
 * Por ahora solo guarda si la capa de trafico de TomTom esta prendida, para
 * que se recuerde entre aperturas de la app (ver [MapaViewModel]).
 */
interface PreferenciasMapa {
    val traficoActivo: Flow<Boolean>
    suspend fun guardarTraficoActivo(activo: Boolean)
}

/** Implementacion en memoria para tests y @Preview: no persiste entre
 * aperturas de la app. La real vive en androidApp con DataStore. */
class PreferenciasMapaEnMemoria : PreferenciasMapa {
    private val estado = MutableStateFlow(false)
    override val traficoActivo: Flow<Boolean> = estado.asStateFlow()
    override suspend fun guardarTraficoActivo(activo: Boolean) {
        estado.value = activo
    }
}
