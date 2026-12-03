package pe.apio.mobile.red

import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.SesionDespacho

/** Error del backend de microservicios; [codigo] es el HTTP (0 = sin conexion). */
class DespachoApiException(message: String, val codigo: Int = 0) : Exception(message)

/**
 * Contrato de la app con el api-gateway de apio-microservicios (login con JWT,
 * flota y emergencias). La implementacion Android usa Retrofit
 * (androidApp/.../red/RetrofitDespachoApi.kt). Todas las llamadas reciben el
 * token del usuario; el backend decide con su rol que puede hacer.
 */
interface DespachoApi {
    suspend fun login(email: String, password: String): SesionDespacho

    /** Login con una cuenta de Google del telefono (POST /auth/google). El
     * backend solo acepta correos ya registrados en APIO. */
    suspend fun loginGoogle(idToken: String): SesionDespacho =
        throw DespachoApiException("El inicio de sesion con Google no esta disponible")

    /** La ambulancia asignada a este conductor (GET /api/flota/ambulancias/mia). */
    suspend fun miAmbulancia(token: String): AmbulanciaDto

    suspend fun emergencias(token: String): List<EmergenciaDto>

    /** Toda la flota (la usa la central de despacho). */
    suspend fun ambulancias(token: String): List<AmbulanciaDto>

    /** Registra una emergencia; el backend le asigna ambulancia (solo despachador o admin). */
    suspend fun crearEmergencia(token: String, latitud: Double, longitud: Double, descripcion: String): EmergenciaDto

    suspend fun actualizarUbicacion(token: String, ambulanciaId: Long, latitud: Double, longitud: Double): AmbulanciaDto

    suspend fun cambiarEstado(token: String, emergenciaId: Long, estado: String): EmergenciaDto

    fun cerrar() {}
}
