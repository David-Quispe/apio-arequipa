package pe.apio.mobile.datos

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pe.apio.mobile.voz.VocesDisponibles

// Un solo DataStore para todas las preferencias simples de la app.
private val Context.dataStorePreferencias by preferencesDataStore(name = "apio_preferencias")

private val CLAVE_TRAFICO_ACTIVO = booleanPreferencesKey("trafico_activo")
private val CLAVE_MAPA_3D = booleanPreferencesKey("mapa_3d_activo")
private val CLAVE_TODOS_LOS_CENTROS = booleanPreferencesKey("ver_todos_los_centros")
private val CLAVE_REPORTE_VOZ = booleanPreferencesKey("reporte_voz_activo")
private val CLAVE_VOZ_ASISTENTE = booleanPreferencesKey("voz_asistente_activo")
private val CLAVE_AVISO_CONTRAFLUJO = booleanPreferencesKey("aviso_contraflujo")
private val CLAVE_AVISO_CRUCE_ROJO = booleanPreferencesKey("aviso_cruce_rojo")
private val CLAVE_SIRENA_SINCRONIZADA = booleanPreferencesKey("sirena_sincronizada")
private val CLAVE_AHORRO_DATOS = booleanPreferencesKey("ahorro_datos")
private val CLAVE_VOZ_REPORTE_ID = stringPreferencesKey("voz_reporte_id")
private val CLAVE_DESTINO_ACTIVO = stringPreferencesKey("destino_activo")
private val CLAVE_PARAMEDICO_RECORDADO = booleanPreferencesKey("paramedico_recordado")

/**
 * Implementacion Android de [PreferenciasMapa] (declarada en el modulo
 * shared) sobre Jetpack DataStore.
 */
class DataStorePreferenciasMapa(private val context: Context) : PreferenciasMapa {

    private fun flag(clave: Preferences.Key<Boolean>, porDefecto: Boolean): Flow<Boolean> =
        context.dataStorePreferencias.data.map { it[clave] ?: porDefecto }

    private suspend fun guardar(clave: Preferences.Key<Boolean>, activo: Boolean) {
        context.dataStorePreferencias.edit { it[clave] = activo }
    }

    override val traficoActivo = flag(CLAVE_TRAFICO_ACTIVO, false)
    override suspend fun guardarTraficoActivo(activo: Boolean) = guardar(CLAVE_TRAFICO_ACTIVO, activo)

    override val mapa3DActivo = flag(CLAVE_MAPA_3D, false)
    override suspend fun guardarMapa3DActivo(activo: Boolean) = guardar(CLAVE_MAPA_3D, activo)

    override val verTodosLosCentros = flag(CLAVE_TODOS_LOS_CENTROS, false)
    override suspend fun guardarVerTodosLosCentros(activo: Boolean) = guardar(CLAVE_TODOS_LOS_CENTROS, activo)

    override val reporteVozActivo = flag(CLAVE_REPORTE_VOZ, true)
    override suspend fun guardarReporteVozActivo(activo: Boolean) = guardar(CLAVE_REPORTE_VOZ, activo)

    override val vozAsistenteActivo = flag(CLAVE_VOZ_ASISTENTE, true)
    override suspend fun guardarVozAsistenteActivo(activo: Boolean) = guardar(CLAVE_VOZ_ASISTENTE, activo)

    override val avisoContraflujo = flag(CLAVE_AVISO_CONTRAFLUJO, true)
    override suspend fun guardarAvisoContraflujo(activo: Boolean) = guardar(CLAVE_AVISO_CONTRAFLUJO, activo)

    override val avisoCruceRojo = flag(CLAVE_AVISO_CRUCE_ROJO, true)
    override suspend fun guardarAvisoCruceRojo(activo: Boolean) = guardar(CLAVE_AVISO_CRUCE_ROJO, activo)

    override val sirenaSincronizada = flag(CLAVE_SIRENA_SINCRONIZADA, false)
    override suspend fun guardarSirenaSincronizada(activo: Boolean) = guardar(CLAVE_SIRENA_SINCRONIZADA, activo)

    override val ahorroDatos = flag(CLAVE_AHORRO_DATOS, false)
    override suspend fun guardarAhorroDatos(activo: Boolean) = guardar(CLAVE_AHORRO_DATOS, activo)

    override val vozReporteId: Flow<String> =
        context.dataStorePreferencias.data.map { it[CLAVE_VOZ_REPORTE_ID] ?: VocesDisponibles.PORDEFECTO }
    override suspend fun guardarVozReporteId(id: String) {
        context.dataStorePreferencias.edit { it[CLAVE_VOZ_REPORTE_ID] = id }
    }

    override val destinoActivo: Flow<String?> =
        context.dataStorePreferencias.data.map { it[CLAVE_DESTINO_ACTIVO] }

    override suspend fun guardarDestinoActivo(nombre: String?) {
        context.dataStorePreferencias.edit {
            if (nombre == null) it.remove(CLAVE_DESTINO_ACTIVO) else it[CLAVE_DESTINO_ACTIVO] = nombre
        }
    }

    override val paramedicoRecordado = flag(CLAVE_PARAMEDICO_RECORDADO, false)
    override suspend fun guardarParamedicoRecordado(recordado: Boolean) =
        guardar(CLAVE_PARAMEDICO_RECORDADO, recordado)
}
