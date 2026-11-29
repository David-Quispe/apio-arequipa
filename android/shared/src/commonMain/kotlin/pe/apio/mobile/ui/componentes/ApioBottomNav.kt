package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

data class ItemNav(val etiqueta: String, val icono: ImageVector, val ruta: String)

/**
 * Barra de navegación flotante del rediseño: 4 tabs (Mapa, Hospitales,
 * Historial, Perfil), ancho fijo 366dp, forma 28/10/28/10. El tab activo
 * tiene fondo apio al 16% y texto apio.
 */
@Composable
fun ApioBottomNav(items: List<ItemNav>, rutaActual: String?, onSeleccionar: (ItemNav) -> Unit, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.width(366.dp).height(64.dp),
        shape = ApioShapes.barraNav,
        color = ApioColors.surface,
        border = BorderStroke(1.dp, ApioColors.line),
        shadowElevation = 8.dp,
    ) {
        Row(Modifier.fillMaxHeight().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            items.forEach { item ->
                val activo = item.ruta == rutaActual
                androidx.compose.foundation.layout.Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp, horizontal = 3.dp)
                        .clip(ApioShapes.tabActivo)
                        .background(if (activo) ApioColors.apio.copy(alpha = 0.16f) else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable { onSeleccionar(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.foundation.layout.Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.wrapContentHeight(),
                    ) {
                        Icon(
                            item.icono,
                            contentDescription = item.etiqueta,
                            tint = if (activo) ApioColors.apio else ApioColors.muted,
                            modifier = Modifier.width(22.dp).height(22.dp),
                        )
                        Text(
                            item.etiqueta,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activo) ApioColors.apio else ApioColors.muted,
                        )
                    }
                }
            }
        }
    }
}
