package pe.apio.mobile

import android.content.Context
import java.io.File
import kotlinx.serialization.json.Json
import pe.apio.mobile.datos.SesionStore
import pe.apio.mobile.modelo.SesionDespacho

/** Archivo privado de la app, en noBackupFilesDir para que el token no
 * termine en las copias de seguridad del celular. */
class SesionEnArchivo(context: Context) : SesionStore {
    private val archivo = File(context.noBackupFilesDir, "sesion.json")

    override fun leer(): SesionDespacho? = runCatching {
        Json.decodeFromString(SesionDespacho.serializer(), archivo.readText())
    }.getOrNull()

    override fun guardar(sesion: SesionDespacho) {
        runCatching { archivo.writeText(Json.encodeToString(SesionDespacho.serializer(), sesion)) }
    }

    override fun borrar() {
        archivo.delete()
    }
}
