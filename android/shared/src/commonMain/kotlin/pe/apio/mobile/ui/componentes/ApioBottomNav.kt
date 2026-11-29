package pe.apio.mobile.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

data class ItemNav(val etiqueta: String, val icono: ImageVector, val ruta: String)

private val ANCHO_BARRA = 366.dp
private val PADDING_FILA = 6.dp

/**
 * Barra de navegación flotante del rediseño: 4 tabs (Mapa, Hospitales,
 * Historial, Perfil), ancho fijo 366dp, forma 28/10/28/10. Un resaltado
 * apio al 16% se desliza de una pestaña a otra (en vez de aparecer y
 * desaparecer de golpe) con un spring suave.
 */
@Composable
fun ApioBottomNav(items: List<ItemNav>, rutaActual: String?, onSeleccionar: (ItemNav) -> Unit, modifier: Modifier = Modifier) {
    val indiceActivo = items.indexOfFirst { it.ruta == rutaActual }.coerceAtLeast(0)
    val anchoItem = (ANCHO_BARRA - PADDING_FILA * 2) / items.size
    val offsetResaltado by animateDpAsState(
        targetValue = anchoItem * indiceActivo,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "offsetResaltadoNav",
    )

    Surface(
        modifier = modifier.width(ANCHO_BARRA).height(64.dp),
        shape = ApioShapes.barraNav,
        color = ApioColors.surface,
        border = BorderStroke(1.dp, ApioColors.line),
        shadowElevation = 8.dp,
    ) {
        Box(Modifier.fillMaxHeight().padding(horizontal = PADDING_FILA)) {
            if (indiceActivo in items.indices) {
                Box(
                    Modifier
                        .offset(x = offsetResaltado)
                        .width(anchoItem)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp, horizontal = 3.dp)
                        .clip(ApioShapes.tabActivo)
                        .background(ApioColors.apio.copy(alpha = 0.16f)),
                )
            }
            Row(Modifier.fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                items.forEach { item ->
                    val activo = item.ruta == rutaActual
                    val colorIcono by animateColorAsState(if (activo) ApioColors.apio else ApioColors.muted, label = "colorTabNav")
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(ApioShapes.tabActivo)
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
                                tint = colorIcono,
                                modifier = Modifier.width(22.dp).height(22.dp),
                            )
                            Text(item.etiqueta, style = MaterialTheme.typography.labelSmall, color = colorIcono)
                        }
                    }
                }
            }
        }
    }
}
