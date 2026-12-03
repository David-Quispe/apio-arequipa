package pe.apio.mobile.modelo

import kotlinx.serialization.Serializable

// Modelos del backend de microservicios (apio-microservicios, via api-gateway).
// Calzan con los DTO de auth-service, flota-service y emergencias-service; los
// campos que la app no usa se ignoran al decodificar (ignoreUnknownKeys).

@Serializable
data class LoginDespachoRequest(val email: String, val password: String)

/** Cuerpo de POST /auth/google: el ID token de la cuenta de Google elegida. */
@Serializable
data class LoginGoogleRequest(val idToken: String)

/** Respuesta de POST /auth/login: el JWT y el rol (ADMIN, DESPACHADOR o CONDUCTOR). */
@Serializable
data class SesionDespacho(
    val token: String,
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: String,
)

@Serializable
data class AmbulanciaDto(
    val id: Long,
    val placa: String,
    val tipo: String,
    val estado: String,
    val latitud: Double,
    val longitud: Double,
    val hospitalBaseNombre: String? = null,
)

@Serializable
data class EmergenciaDto(
    val id: Long,
    val latitud: Double,
    val longitud: Double,
    val descripcion: String? = null,
    val estado: String,
    val ambulanciaAsignadaId: Long? = null,
    val distanciaMetros: Double? = null,
    val duracionSegundos: Double? = null,
    val etaMinutos: Double? = null,
    val observacion: String? = null,
)

@Serializable
data class UbicacionRequest(val latitud: Double, val longitud: Double)

@Serializable
data class CrearEmergenciaRequest(val latitud: Double, val longitud: Double, val descripcion: String)

@Serializable
data class EstadoRequest(val estado: String)

/** Cuerpo de error de los microservicios: {"momento", "status", "mensaje"}. */
@Serializable
data class ErrorDespacho(val mensaje: String? = null)
