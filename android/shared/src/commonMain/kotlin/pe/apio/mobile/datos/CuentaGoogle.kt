package pe.apio.mobile.datos

/** Resultado de pedirle al telefono una cuenta de Google. */
sealed interface ResultadoCuentaGoogle {
    /** El usuario eligio una cuenta: [idToken] va a POST /auth/google. */
    data class Elegida(val idToken: String) : ResultadoCuentaGoogle

    /** Cerro la hoja de cuentas sin elegir: no es un error. */
    data object Cancelado : ResultadoCuentaGoogle

    data class Fallo(val mensaje: String) : ResultadoCuentaGoogle
}

/**
 * Abre el selector de cuentas de Google del telefono. La implementacion vive
 * en androidApp (Credential Manager necesita la Activity) y llega a App()
 * como parametro, igual que el motor de voz: :shared no conoce Android.
 */
fun interface SelectorCuentaGoogle {
    suspend fun elegir(): ResultadoCuentaGoogle
}
