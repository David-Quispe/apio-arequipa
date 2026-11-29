package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioShapes

/**
 * Chip del rediseño: punto de color + texto, fondo del color al 12% y
 * borde al 60%. Se usa para privilegios legales, estados (fluido/lento/
 * detenido) y filtros.
 */
@Composable
fun ApioChip(texto: String, color: Color, modifier: Modifier = Modifier, conPunto: Boolean = true) {
    Surface(
        modifier = modifier,
        shape = ApioShapes.chip,
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.6f)),
    ) {
        Row(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (conPunto) {
                androidx.compose.foundation.layout.Box(Modifier.size(8.dp).background(color, CircleShape))
                androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
            }
            Text(texto, style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}
