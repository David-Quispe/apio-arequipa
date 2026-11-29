package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors

/**
 * Barra de capacidad de un servicio del hospital (UCI, shock-trauma,
 * quirófano): [libres] de [total], verde si hay la mayoría libres, ámbar
 * si queda poco. Dato de ejemplo -- ningún backend (RENIPRESS, APIO) publica
 * ocupación en tiempo real todavía, ver DetalleHospital.
 */
@Composable
fun BarraCapacidad(etiqueta: String, libres: Int, total: Int, modifier: Modifier = Modifier) {
    val proporcion = if (total == 0) 0f else libres.toFloat() / total
    val color = when {
        total == 0 -> ApioColors.muted
        proporcion >= 0.4f -> ApioColors.ok
        proporcion > 0f -> ApioColors.amber
        else -> ApioColors.danger
    }
    Column(modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium, color = ApioColors.texto)
            Text("$libres/$total libres", style = MaterialTheme.typography.labelMedium, color = color)
        }
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).background(ApioColors.line, RoundedCornerShape(4.dp))) {
            Box(
                Modifier
                    .fillMaxWidth(proporcion.coerceIn(0f, 1f))
                    .height(8.dp)
                    .background(color, RoundedCornerShape(4.dp)),
            )
        }
    }
}
