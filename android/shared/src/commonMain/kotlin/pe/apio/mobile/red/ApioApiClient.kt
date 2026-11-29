package pe.apio.mobile.red

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import pe.apio.mobile.modelo.ErrorResponse
import pe.apio.mobile.modelo.EstablecimientosResponse
import pe.apio.mobile.modelo.RecomendacionRequest
import pe.apio.mobile.modelo.RecomendacionResponse
import pe.apio.mobile.modelo.ReporteEnviadoResponse
import pe.apio.mobile.modelo.ReportePrehospitalarioDto
import pe.apio.mobile.modelo.RouteResponse
import pe.apio.mobile.modelo.TrafficResponse

/** Se lanza cuando el backend responde con un error propio (400/502, con
 * {"detail": "..."}) en vez de un fallo de red -- ver route.py. */
class ApioApiException(message: String) : Exception(message)

/**
 * Cliente HTTP hacia el mismo backend FastAPI que ya usan la PWA y la demo
 * (ver backend/app/api/routes/route.py y traffic.py). No cambia nada del
 * backend -- esta app es un cliente mas.
 */
class ApioApiClient(private val baseUrl: String) : ApioApi {
    private val client = HttpClient(motorHttpCliente()) {
        expectSuccess = true
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    override suspend fun obtenerRuta(
        origenLat: Double,
        origenLon: Double,
        destLat: Double,
        destLon: Double,
    ): RouteResponse = manejarErrores {
        client.get("$baseUrl/route") {
            parameter("origin_lat", origenLat)
            parameter("origin_lon", origenLon)
            parameter("dest_lat", destLat)
            parameter("dest_lon", destLon)
        }.body()
    }

    override suspend fun obtenerTrafico(): TrafficResponse = manejarErrores {
        client.get("$baseUrl/traffic").body()
    }

    /** Todos los establecimientos de salud de Arequipa (RENIPRESS + OSM). */
    override suspend fun obtenerEstablecimientos(): EstablecimientosResponse = manejarErrores {
        client.get("$baseUrl/establecimientos").body()
    }

    /** Recomendacion del LLM (Gemini) generada en el backend: la API key
     * nunca viaja dentro del APK. Un 503 significa "IA no disponible". */
    override suspend fun obtenerRecomendacionIa(datos: RecomendacionRequest): RecomendacionResponse = manejarErrores {
        client.post("$baseUrl/ia/recomendacion") {
            contentType(ContentType.Application.Json)
            setBody(datos)
        }.body()
    }

    // TODO(backend): endpoint aun no implementado, ver ApioApi.enviarReporte
    override suspend fun enviarReporte(datos: ReportePrehospitalarioDto): ReporteEnviadoResponse = manejarErrores {
        client.post("$baseUrl/reportes") {
            contentType(ContentType.Application.Json)
            setBody(datos)
        }.body()
    }

    /** Libera el motor HTTP; lo llama el ViewModel en onCleared(). */
    override fun cerrar() {
        client.close()
    }

    private suspend fun <T> manejarErrores(bloque: suspend () -> T): T {
        try {
            return bloque()
        } catch (e: ClientRequestException) {
            throw ApioApiException(mensajeDeError(e) ?: "No se pudo calcular la ruta")
        } catch (e: ServerResponseException) {
            throw ApioApiException(mensajeDeError(e) ?: "El backend no pudo procesar la solicitud")
        }
    }

    private suspend fun mensajeDeError(e: Exception): String? = try {
        val respuesta = when (e) {
            is ClientRequestException -> e.response
            is ServerResponseException -> e.response
            else -> return null
        }
        respuesta.body<ErrorResponse>().detail
    } catch (_: Exception) {
        null
    }
}
