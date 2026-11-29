package pe.apio.mobile.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/** Estado de ocupación de emergencia del hospital (sin dato real todavía
 * -- ver TarjetaHospital.kt / DetalleHospital, donde se marca como fake). */
enum class EstadoEmergencia { LIBRE, MEDIA, SATURADA, DESCONOCIDO }

@Composable
fun ApioText(
    texto: String,
    modifier: Modifier = Modifier,
    estilo: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = ApioColors.texto,
    maxLineas: Int = Int.MAX_VALUE,
) {
    androidx.compose.material3.Text(
        texto,
        modifier = modifier,
        style = estilo,
        color = color,
        maxLines = maxLineas,
        overflow = if (maxLineas == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

/**
 * Tarjeta de hospital en la lista (pantalla 03): ETA grande, chip de
 * recomendado para el primero de la lista, y el estado de emergencia
 * (libre/media/saturada) -- ver nota de [EstadoEmergencia], es dato de
 * ejemplo porque RENIPRESS no publica ocupación en tiempo real.
 */
@Composable
fun TarjetaHospital(
    nombre: String,
    subtitulo: String,
    etaTexto: String,
    etaEsReal: Boolean,
    distanciaTexto: String,
    emergencia: EstadoEmergencia,
    esRecomendado: Boolean,
    esRutaActiva: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorFondo by animateColorAsState(
        if (esRutaActiva) ApioColors.apio.copy(alpha = 0.12f) else ApioColors.surface,
        tween(300),
        label = "colorTarjetaHospital",
    )
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = ApioShapes.tarjeta,
        color = colorFondo,
        border = BorderStroke(1.dp, if (esRutaActiva) ApioColors.apio else ApioColors.line),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).background(ApioColors.apio.copy(alpha = 0.14f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(IconosApio.Hospital, contentDescription = null, tint = ApioColors.apio)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    if (esRecomendado) {
                        ApioChip("RECOMENDADO", ApioColors.apio, conPunto = false)
                        Spacer(Modifier.width(4.dp))
                    }
                    ApioText(nombre, estilo = MaterialTheme.typography.titleMedium, maxLineas = 1)
                    ApioText(subtitulo, estilo = MaterialTheme.typography.bodySmall, color = ApioColors.muted, maxLineas = 1)
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    ApioText(etaTexto, estilo = MaterialTheme.typography.titleLarge, color = ApioColors.apio)
                    ApioText(
                        if (etaEsReal) "con tráfico" else distanciaTexto,
                        estilo = MaterialTheme.typography.labelSmall,
                        color = ApioColors.muted,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (texto, color) = when (emergencia) {
                    EstadoEmergencia.LIBRE -> "Emergencia libre" to ApioColors.ok
                    EstadoEmergencia.MEDIA -> "Emergencia media" to ApioColors.amber
                    EstadoEmergencia.SATURADA -> "Emergencia saturada" to ApioColors.danger
                    EstadoEmergencia.DESCONOCIDO -> "Sin dato de ocupación" to ApioColors.muted
                }
                ApioChip(texto, color)
                if (esRutaActiva) {
                    Spacer(Modifier.width(8.dp))
                    ApioChip("Ruta activa", ApioColors.apio, conPunto = false)
                }
            }
        }
    }
}
