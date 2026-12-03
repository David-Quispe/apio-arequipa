package pe.apio.mobile.red

import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.CrearEmergenciaRequest
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.EstadoRequest
import pe.apio.mobile.modelo.LoginDespachoRequest
import pe.apio.mobile.modelo.LoginGoogleRequest
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.modelo.UbicacionRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Endpoints del api-gateway de apio-microservicios. Las rutas son relativas a
 * la base URL del gateway (por ejemplo http://10.0.2.2:8080/). El JWT va en el
 * header Authorization de cada llamada protegida.
 */
interface DespachoRetrofitService {

    @POST("auth/login")
    suspend fun login(@Body datos: LoginDespachoRequest): SesionDespacho

    @POST("auth/google")
    suspend fun loginGoogle(@Body datos: LoginGoogleRequest): SesionDespacho

    @GET("api/flota/ambulancias/mia")
    suspend fun miAmbulancia(@Header("Authorization") autorizacion: String): AmbulanciaDto

    @GET("api/emergencias")
    suspend fun emergencias(@Header("Authorization") autorizacion: String): List<EmergenciaDto>

    @GET("api/flota/ambulancias")
    suspend fun ambulancias(@Header("Authorization") autorizacion: String): List<AmbulanciaDto>

    @POST("api/emergencias")
    suspend fun crearEmergencia(
        @Header("Authorization") autorizacion: String,
        @Body datos: CrearEmergenciaRequest,
    ): EmergenciaDto

    @PATCH("api/flota/ambulancias/{id}/ubicacion")
    suspend fun actualizarUbicacion(
        @Header("Authorization") autorizacion: String,
        @Path("id") id: Long,
        @Body datos: UbicacionRequest,
    ): AmbulanciaDto

    @PATCH("api/emergencias/{id}/estado")
    suspend fun cambiarEstado(
        @Header("Authorization") autorizacion: String,
        @Path("id") id: Long,
        @Body datos: EstadoRequest,
    ): EmergenciaDto
}
