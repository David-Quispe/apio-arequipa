package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/**
 * Fila de un servicio en el Historial: fecha/hora, chip de estado del
 * reporte, ruta origen → hospital, duración y distancia.
 *
 * [reporteEnviado] es un dato de ejemplo: el historial (tabla "traslados"
 * de Room) no guarda todavía si ese traslado tuvo un reporte de voz
 * asociado -- ver PantallaHistorial.kt.
 */
@Composable
fun TarjetaServicio(
    fechaHora: String,
    origen: String,
    destino: String,
    duracionTexto: String,
    distanciaTexto: String,
    reporteEnviado: Boolean?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ApioShapes.tarjetaChica,
        color = ApioColors.surface,
        border = BorderStroke(1.dp, ApioColors.line),
    ) {
        Column(androidx.compose.ui.Modifier.padding(14.dp)) {
            Row(
                modifier = androidx.compose.ui.Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
            ) {
                Text(fechaHora, style = MaterialTheme.typography.labelMedium, color = ApioColors.muted)
                if (reporteEnviado != null) {
                    ApioChip(
                        if (reporteEnviado) "Reporte enviado" else "Reporte pendiente",
                        if (reporteEnviado) ApioColors.ok else ApioColors.amber,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "$origen → $destino",
                style = MaterialTheme.typography.bodyLarge,
                color = ApioColors.texto,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "$duracionTexto · $distanciaTexto",
                style = MaterialTheme.typography.bodySmall,
                color = ApioColors.muted,
            )
        }
    }
}
