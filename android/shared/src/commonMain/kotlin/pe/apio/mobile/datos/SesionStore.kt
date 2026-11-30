package pe.apio.mobile.datos

import pe.apio.mobile.modelo.SesionDespacho

/** Recuerda la sesion de conductor o despacho entre aperturas de la app.
 * Guarda el token, nunca la contrasena. */
interface SesionStore {
    fun leer(): SesionDespacho?
    fun guardar(sesion: SesionDespacho)
    fun borrar()
}
