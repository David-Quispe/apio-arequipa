package pe.apio.mobile.ui.pantallas

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.apio.mobile.mapa.MapaApio
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.ui.EstadoPantalla
import pe.apio.mobile.ui.EstadoRuta
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.componentes.ApioButton
import pe.apio.mobile.ui.componentes.ApioCard
import pe.apio.mobile.ui.componentes.ApioChip
import pe.apio.mobile.ui.componentes.BarraCapacidad
import pe.apio.mobile.ui.formatearKmCorto
import pe.apio.mobile.ui.minutosCortos
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/**
 * Pantalla "06 · Detalle de hospital" del rediseño. El ETA/distancia/
 * tráfico son reales: la pantalla llega después de llamar a
 * `MapaViewModel.seleccionarHospital`, así que [estado] es el mismo que ve
 * el mapa. La capacidad de emergencia (UCI, shock-trauma, quirófano) y las
 * especialidades son datos de ejemplo -- RENIPRESS no publica ocupación en
 * tiempo real (ver [capacidadEjemplo]).
 */
@Composable
fun PantallaDetalleHospital(
    hospital: Hospital,
    origen: LatLon,
    estado: EstadoPantalla,
    camposReporteListos: Int,
    totalCamposReporte: Int,
    onVolver: () -> Unit,
    onIrAhora: () -> Unit,
    onReportePrevio: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ruta = (estado as? EstadoPantalla.Exito)?.ruta

    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(IconosApio.Cerrar, contentDescription = "Volver", tint = ApioColors.texto)
            }
            Column {
                Text(hospital.nombre, style = MaterialTheme.typography.titleLarge, color = ApioColors.texto)
                Text(
                    listOfNotNull(hospital.tipo, hospital.distrito, if (hospital.emergencia) "Emergencia 24 h" else null)
                        .joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = ApioColors.muted,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        ApioCard(forma = ApioShapes.tarjetaChica, padding = 0.dp) {
            MapaApio(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                origen = origen,
                hospitales = listOf(hospital),
                rutaPuntos = ruta?.puntos ?: emptyList(),
                oscuro = false,
            )
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TarjetaDatoChica("ETA", if (ruta != null) "${minutosCortos(ruta.tiempoSConTrafico)} min" else "…", ApioColors.apio, Modifier.weight(1f))
            TarjetaDatoChica("Distancia", if (ruta != null) formatearKmCorto(ruta.distanciaM) else "…", ApioColors.texto, Modifier.weight(1f))
            val colorTrafico = when {
                ruta == null -> ApioColors.muted
                ruta.tiempoSConTrafico > ruta.tiempoS * 1.25 -> ApioColors.danger
                ruta.tiempoSConTrafico > ruta.tiempoS * 1.08 -> ApioColors.amber
                else -> ApioColors.ok
            }
            TarjetaDatoChica(
                "Tráfico",
                when {
                    ruta == null -> "…"
                    colorTrafico == ApioColors.danger -> "Pesado"
                    colorTrafico == ApioColors.amber -> "Moderado"
                    else -> "Fluido"
                },
                colorTrafico,
                Modifier.weight(1f),
            )
        }
        if (ruta == null && estado is EstadoPantalla.Cargando) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.height(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text("Calculando la ruta…", style = MaterialTheme.typography.bodySmall, color = ApioColors.muted)
            }
        }

        Spacer(Modifier.height(16.dp))
        val capacidad = capacidadEjemplo(hospital.nombre)
        ApioCard {
            Column {
                Text("Capacidad de emergencia", style = MaterialTheme.typography.titleMedium, color = ApioColors.texto)
                Text(
                    "Dato de ejemplo · hace ${capacidad.minutosAtras} min",
                    style = MaterialTheme.typography.labelSmall,
                    color = ApioColors.muted,
                )
                Spacer(Modifier.height(12.dp))
                BarraCapacidad("UCI", capacidad.uciLibres, capacidad.uciTotal)
                Spacer(Modifier.height(10.dp))
                BarraCapacidad("Shock-trauma", capacidad.shockLibres, capacidad.shockTotal)
                Spacer(Modifier.height(10.dp))
                BarraCapacidad("Quirófano", capacidad.quirofanoLibres, capacidad.quirofanoTotal)
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            capacidad.especialidades.forEach { ApioChip(it, ApioColors.apio, conPunto = false) }
        }

        Spacer(Modifier.height(16.dp))
        ApioCard(color = ApioColors.mint.copy(alpha = 0.1f)) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(IconosApio.Microfono, contentDescription = null, tint = ApioColors.mint, modifier = Modifier.height(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reporte previo al hospital", style = MaterialTheme.typography.titleMedium, color = ApioColors.mint)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "$camposReporteListos de $totalCamposReporte campos listos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApioColors.texto,
                )
                Spacer(Modifier.height(10.dp))
                ApioButton("Ver documento", onClick = onReportePrevio, modifier = Modifier.fillMaxWidth())
            }
        }

        Spacer(Modifier.height(16.dp))
        ApioButton("Ir ahora", onClick = onIrAhora, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun TarjetaDatoChica(etiqueta: String, valor: String, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    ApioCard(modifier = modifier, forma = ApioShapes.tarjetaChica) {
        Column {
            Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = ApioColors.muted)
            Text(valor, style = MaterialTheme.typography.titleMedium, color = color)
        }
    }
}

/** Dato de ejemplo (sin backend de ocupación): determinístico por nombre
 * de hospital, para que no "salte" en cada recomposición. */
private data class CapacidadEjemplo(
    val uciLibres: Int,
    val uciTotal: Int,
    val shockLibres: Int,
    val shockTotal: Int,
    val quirofanoLibres: Int,
    val quirofanoTotal: Int,
    val especialidades: List<String>,
    val minutosAtras: Int,
)

private fun capacidadEjemplo(nombreHospital: String): CapacidadEjemplo {
    val semilla = kotlin.math.abs(nombreHospital.hashCode())
    val uciTotal = 6 + semilla % 5
    val shockTotal = 3 + semilla % 3
    val quirofanoTotal = 2 + semilla % 3
    val todasEspecialidades = listOf("Trauma", "Cardiología", "Pediatría", "Neurología", "Gineco-obstetricia", "Cirugía general")
    return CapacidadEjemplo(
        uciLibres = semilla % (uciTotal + 1),
        uciTotal = uciTotal,
        shockLibres = (semilla / 7) % (shockTotal + 1),
        shockTotal = shockTotal,
        quirofanoLibres = (semilla / 13) % (quirofanoTotal + 1),
        quirofanoTotal = quirofanoTotal,
        especialidades = todasEspecialidades.filterIndexed { i, _ -> (semilla shr i) and 1 == 1 }.ifEmpty { listOf("Trauma") },
        minutosAtras = 2 + semilla % 20,
    )
}
