package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/**
 * Tarjeta base del rediseño: forma "hoja" (esquinas asimétricas), fondo
 * surface y borde line sutil. Todas las tarjetas de la app (hospital,
 * formulario, resumen) se apoyan en esta.
 */
@Composable
fun ApioCard(
    modifier: Modifier = Modifier,
    forma: Shape = ApioShapes.tarjeta,
    color: androidx.compose.ui.graphics.Color = ApioColors.surface,
    conBorde: Boolean = true,
    padding: androidx.compose.ui.unit.Dp = 16.dp,
    contenido: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = forma,
        color = color,
        border = if (conBorde) BorderStroke(1.dp, ApioColors.line) else null,
    ) {
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) { contenido() }
    }
}
