package pe.apio.mobile.red

import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.CrearEmergenciaRequest
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.ErrorDespacho
import pe.apio.mobile.modelo.EstadoRequest
import pe.apio.mobile.modelo.LoginDespachoRequest
import pe.apio.mobile.modelo.LoginGoogleRequest
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.modelo.UbicacionRequest
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

/**
 * Implementacion Android de [DespachoApi] con Retrofit + OkHttp contra el
 * api-gateway de apio-microservicios. Traduce los errores HTTP (con el
 * "mensaje" que devuelven los microservicios) y los de red a
 * [DespachoApiException], para que el ViewModel no dependa de Retrofit.
 */
class RetrofitDespachoApi(baseUrl: String) : DespachoApi {

    private val json = Json { ignoreUnknownKeys = true }

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val servicio: DespachoRetrofitService = Retrofit.Builder()
        .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
        .client(okHttp)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(DespachoRetrofitService::class.java)

    override suspend fun login(email: String, password: String): SesionDespacho =
        llamar("No se pudo iniciar sesion") { servicio.login(LoginDespachoRequest(email, password)) }

    override suspend fun loginGoogle(idToken: String): SesionDespacho =
        llamar("No se pudo iniciar sesion con Google") { servicio.loginGoogle(LoginGoogleRequest(idToken)) }

    override suspend fun miAmbulancia(token: String): AmbulanciaDto =
        llamar("No tienes una ambulancia asignada") { servicio.miAmbulancia(bearer(token)) }

    override suspend fun emergencias(token: String): List<EmergenciaDto> =
        llamar("No se pudieron consultar las emergencias") { servicio.emergencias(bearer(token)) }

    override suspend fun ambulancias(token: String): List<AmbulanciaDto> =
        llamar("No se pudieron consultar las ambulancias") { servicio.ambulancias(bearer(token)) }

    override suspend fun crearEmergencia(
        token: String,
        latitud: Double,
        longitud: Double,
        descripcion: String,
    ): EmergenciaDto = llamar("No se pudo registrar la emergencia") {
        servicio.crearEmergencia(bearer(token), CrearEmergenciaRequest(latitud, longitud, descripcion))
    }

    override suspend fun actualizarUbicacion(
        token: String,
        ambulanciaId: Long,
        latitud: Double,
        longitud: Double,
    ): AmbulanciaDto = llamar("No se pudo enviar la ubicacion") {
        servicio.actualizarUbicacion(bearer(token), ambulanciaId, UbicacionRequest(latitud, longitud))
    }

    override suspend fun cambiarEstado(token: String, emergenciaId: Long, estado: String): EmergenciaDto =
        llamar("No se pudo cambiar el estado") {
            servicio.cambiarEstado(bearer(token), emergenciaId, EstadoRequest(estado))
        }

    override fun cerrar() {
        okHttp.dispatcher.executorService.shutdown()
        // Cerrar conexiones HTTPS escribe en la red: no puede ir en el hilo principal.
        Thread { okHttp.connectionPool.evictAll() }.start()
    }

    private fun bearer(token: String) = "Bearer $token"

    private suspend fun <T> llamar(mensajePorDefecto: String, bloque: suspend () -> T): T {
        try {
            return bloque()
        } catch (e: HttpException) {
            val detalle = try {
                e.response()?.errorBody()?.string()?.let {
                    json.decodeFromString(ErrorDespacho.serializer(), it).mensaje
                }
            } catch (_: Exception) {
                null
            }
            throw DespachoApiException(detalle ?: mensajePorDefecto, e.code())
        } catch (e: IOException) {
            throw DespachoApiException("Sin conexion con el servidor de despacho")
        }
    }
}
