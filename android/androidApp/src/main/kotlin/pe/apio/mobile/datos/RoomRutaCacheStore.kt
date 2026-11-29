package pe.apio.mobile.datos

import android.content.Context
import androidx.glance.appwidget.updateAll
import pe.apio.mobile.datos.room.ApioDatabase
import pe.apio.mobile.datos.room.HospitalEntity
import pe.apio.mobile.datos.room.PuntoRuta
import pe.apio.mobile.datos.room.ReporteBorradorEntity
import pe.apio.mobile.datos.room.TrasladoEntity
import pe.apio.mobile.datos.room.UltimaRutaEntity
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.modelo.Traslado
import pe.apio.mobile.ui.EstadoRuta
import pe.apio.mobile.voz.CampoReporte
import pe.apio.mobile.voz.ReportePrehospitalario
import pe.apio.mobile.widget.ApioQuickWidget

/**
 * Implementacion Android de [RutaCacheStore] (declarada en el modulo
 * shared) sobre Room. Traduce entre los modelos de la app y las entidades
 * de la base de datos. La ultima ruta se guarda sin los privilegios
 * cruzados a proposito: si se usa el cache es porque no hay red, y lo que
 * importa es el camino y el ETA, no los chips de privilegio.
 *
 * [context] solo se usa para refrescar el widget "APIO Rapido" (ver
 * registrarTraslado) cuando se guarda una ruta nueva en el historial.
 */
class RoomRutaCacheStore(private val context: Context, db: ApioDatabase) : RutaCacheStore {

    private val hospitalDao = db.hospitalDao()
    private val rutaDao = db.rutaDao()
    private val trasladoDao = db.trasladoDao()
    private val reporteBorradorDao = db.reporteBorradorDao()

    override suspend fun guardarHospitales(hospitales: List<Hospital>) {
        hospitalDao.reemplazarTodos(hospitales.map { it.aEntidad() })
    }

    override suspend fun obtenerHospitalesCache(): List<Hospital> =
        hospitalDao.obtenerTodos().map { it.aModelo() }

    override suspend fun guardarUltimaRuta(ruta: EstadoRuta) {
        rutaDao.guardar(
            UltimaRutaEntity(
                destinoNombre = ruta.destino.nombre,
                destinoTipo = ruta.destino.tipo,
                destinoLat = ruta.destino.posicion.lat,
                destinoLon = ruta.destino.posicion.lon,
                distanciaM = ruta.distanciaM,
                tiempoS = ruta.tiempoS,
                tiempoSConTrafico = ruta.tiempoSConTrafico,
                avenidasTrafico = ruta.avenidasTraficoCruzadas,
                puntos = ruta.puntos.map { PuntoRuta(it.lat, it.lon) },
            ),
        )
    }

    override suspend fun obtenerUltimaRutaCache(destinoNombre: String): EstadoRuta? {
        val guardada = rutaDao.obtenerPorDestino(destinoNombre) ?: return null
        return EstadoRuta(
            destino = Hospital(
                nombre = guardada.destinoNombre,
                tipo = guardada.destinoTipo,
                posicion = LatLon(guardada.destinoLat, guardada.destinoLon),
            ),
            distanciaM = guardada.distanciaM,
            tiempoS = guardada.tiempoS,
            tiempoSConTrafico = guardada.tiempoSConTrafico,
            privilegiosCruzados = emptyList(),
            avenidasTraficoCruzadas = guardada.avenidasTrafico,
            puntos = guardada.puntos.map { LatLon(it.lat, it.lon) },
        )
    }

    override suspend fun registrarTraslado(traslado: Traslado) {
        trasladoDao.insertar(
            TrasladoEntity(
                destino = traslado.destino,
                tipoDestino = traslado.tipoDestino,
                fechaMs = traslado.fechaMs,
                distanciaM = traslado.distanciaM,
                tiempoS = traslado.tiempoS,
                tiempoSConTrafico = traslado.tiempoSConTrafico,
                privilegioPrincipal = traslado.privilegioPrincipal,
            ),
        )
        // La "ultima ruta" y los accesos rapidos del widget salen de esta
        // misma tabla (ver ApioWidgetRepository): cada ruta calculada lo
        // actualiza. Best-effort: si Glance falla, el traslado ya quedo guardado.
        try {
            ApioQuickWidget().updateAll(context)
        } catch (_: Exception) {
        }
    }

    override suspend fun obtenerTraslados(limite: Int): List<Traslado> =
        trasladoDao.obtenerRecientes(limite).map {
            Traslado(
                destino = it.destino,
                tipoDestino = it.tipoDestino,
                fechaMs = it.fechaMs,
                distanciaM = it.distanciaM,
                tiempoS = it.tiempoS,
                tiempoSConTrafico = it.tiempoSConTrafico,
                privilegioPrincipal = it.privilegioPrincipal,
            )
        }

    override suspend fun guardarBorradorReporte(borrador: ReportePrehospitalario) {
        reporteBorradorDao.guardar(borrador.aEntidad())
    }

    override suspend fun obtenerBorradorReporte(): ReportePrehospitalario? =
        reporteBorradorDao.obtener()?.aModelo()

    override suspend fun borrarBorradorReporte() {
        reporteBorradorDao.borrar()
    }
}

private fun Hospital.aEntidad() = HospitalEntity(
    clave = codigo ?: nombre,
    nombre = nombre,
    tipo = tipo,
    lat = posicion.lat,
    lon = posicion.lon,
    codigo = codigo,
    categoria = categoria,
    emergencia = emergencia,
    distrito = distrito,
    telefono = telefono,
)

private fun HospitalEntity.aModelo() = Hospital(
    nombre = nombre,
    tipo = tipo,
    posicion = LatLon(lat, lon),
    codigo = codigo,
    categoria = categoria,
    emergencia = emergencia,
    distrito = distrito,
    telefono = telefono,
)

private fun ReportePrehospitalario.aEntidad() = ReporteBorradorEntity(
    hospitalDestino = hospitalDestino,
    etaMinutos = etaMinutos,
    edadAproximada = valor(CampoReporte.EDAD_APROXIMADA).ifBlank { null },
    sexo = valor(CampoReporte.SEXO).ifBlank { null },
    motivoEmergencia = valor(CampoReporte.MOTIVO_EMERGENCIA).ifBlank { null },
    nivelConsciencia = valor(CampoReporte.NIVEL_CONSCIENCIA).ifBlank { null },
    frecuenciaCardiaca = valor(CampoReporte.FRECUENCIA_CARDIACA).ifBlank { null },
    presionArterial = valor(CampoReporte.PRESION_ARTERIAL).ifBlank { null },
    spo2 = valor(CampoReporte.SPO2).ifBlank { null },
    frecuenciaRespiratoria = valor(CampoReporte.FRECUENCIA_RESPIRATORIA).ifBlank { null },
    temperatura = valor(CampoReporte.TEMPERATURA).ifBlank { null },
    alergias = valor(CampoReporte.ALERGIAS).ifBlank { null },
    medicacionActual = valor(CampoReporte.MEDICACION_ACTUAL).ifBlank { null },
    antecedentes = valor(CampoReporte.ANTECEDENTES).ifBlank { null },
    intervencionesRealizadas = valor(CampoReporte.INTERVENCIONES_REALIZADAS).ifBlank { null },
    horaInicio = valor(CampoReporte.HORA_INICIO).ifBlank { null },
    camposPendientes = camposPendientes.map { it.clave },
    finalizado = finalizado,
)

private fun ReporteBorradorEntity.aModelo(): ReportePrehospitalario {
    val valores = buildMap {
        edadAproximada?.let { put(CampoReporte.EDAD_APROXIMADA, it) }
        sexo?.let { put(CampoReporte.SEXO, it) }
        motivoEmergencia?.let { put(CampoReporte.MOTIVO_EMERGENCIA, it) }
        nivelConsciencia?.let { put(CampoReporte.NIVEL_CONSCIENCIA, it) }
        frecuenciaCardiaca?.let { put(CampoReporte.FRECUENCIA_CARDIACA, it) }
        presionArterial?.let { put(CampoReporte.PRESION_ARTERIAL, it) }
        spo2?.let { put(CampoReporte.SPO2, it) }
        frecuenciaRespiratoria?.let { put(CampoReporte.FRECUENCIA_RESPIRATORIA, it) }
        temperatura?.let { put(CampoReporte.TEMPERATURA, it) }
        alergias?.let { put(CampoReporte.ALERGIAS, it) }
        medicacionActual?.let { put(CampoReporte.MEDICACION_ACTUAL, it) }
        antecedentes?.let { put(CampoReporte.ANTECEDENTES, it) }
        intervencionesRealizadas?.let { put(CampoReporte.INTERVENCIONES_REALIZADAS, it) }
        horaInicio?.let { put(CampoReporte.HORA_INICIO, it) }
    }
    return ReportePrehospitalario(
        hospitalDestino = hospitalDestino,
        etaMinutos = etaMinutos,
        valores = valores,
        camposPendientes = camposPendientes.mapNotNull(CampoReporte::porClave).toSet(),
        finalizado = finalizado,
    )
}
