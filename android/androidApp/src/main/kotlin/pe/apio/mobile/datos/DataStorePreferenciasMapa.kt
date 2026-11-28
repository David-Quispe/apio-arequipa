package pe.apio.mobile.datos

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Un solo DataStore para todas las preferencias simples de la app (hoy solo
// el trafico; si se agregan mas, van como otra clave de este mismo archivo).
private val Context.dataStorePreferencias by preferencesDataStore(name = "apio_preferencias")
private val CLAVE_TRAFICO_ACTIVO = booleanPreferencesKey("trafico_activo")

/**
 * Implementacion Android de [PreferenciasMapa] (declarada en el modulo
 * shared) sobre Jetpack DataStore.
 */
class DataStorePreferenciasMapa(private val context: Context) : PreferenciasMapa {

    override val traficoActivo: Flow<Boolean> =
        context.dataStorePreferencias.data.map { it[CLAVE_TRAFICO_ACTIVO] ?: false }

    override suspend fun guardarTraficoActivo(activo: Boolean) {
        context.dataStorePreferencias.edit { it[CLAVE_TRAFICO_ACTIVO] = activo }
    }
}
