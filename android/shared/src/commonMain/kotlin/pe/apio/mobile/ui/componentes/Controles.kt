package pe.apio.mobile.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/**
 * Interruptor propio del rediseño (46x26): activo = fondo apio con perilla
 * forest a la derecha; inactivo = fondo surfaceHi con borde line y perilla
 * muted a la izquierda.
 */
@Composable
fun ApioToggle(activo: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val fondo by animateColorAsState(if (activo) ApioColors.apio else ApioColors.surfaceHi, label = "fondoToggle")
    val perilla by animateColorAsState(if (activo) ApioColors.forest else ApioColors.muted, label = "perillaToggle")
    val offset by animateDpAsState(if (activo) 20.dp else 0.dp, tween(180), label = "offsetToggle")

    val borde = if (activo) null else BorderStroke(1.dp, ApioColors.line)
    Box(
        modifier
            .size(width = 46.dp, height = 26.dp)
            .clickable(onClick = { onToggle(!activo) })
            .background(fondo, RoundedCornerShape(13.dp))
            .then(if (borde != null) Modifier.border(borde, RoundedCornerShape(13.dp)) else Modifier),
    ) {
        Box(
            Modifier
                .padding(start = 3.dp + offset, top = 3.dp)
                .size(20.dp)
                .background(perilla, CircleShape),
        )
    }
}

/**
 * Fila de ajuste: tile de ícono 36dp con color al 14%, título, subtítulo
 * opcional, y una acción al final (toggle, chevron, valor de texto).
 */
@Composable
fun FilaAjuste(
    icono: ImageVector,
    titulo: String,
    subtitulo: String? = null,
    colorIcono: Color = ApioColors.apio,
    modifier: Modifier = Modifier,
    accion: @Composable () -> Unit = {},
) {
    Row(
        modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).background(colorIcono.copy(alpha = 0.14f), RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icono, contentDescription = null, tint = colorIcono, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge, color = ApioColors.texto)
            if (subtitulo != null) {
                Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = ApioColors.muted)
            }
        }
        Spacer(Modifier.width(8.dp))
        accion()
    }
}

/** Chevron simple para filas de navegación (sin toggle). */
@Composable
fun FlechaAjuste() {
    Text("›", style = MaterialTheme.typography.titleLarge, color = ApioColors.muted)
}

/**
 * Grupo de ajustes: etiqueta en mayúsculas apio con tracking, y una tarjeta
 * con [filas] separadas por divisores (ver Configuración y Perfil).
 */
@Composable
fun GrupoAjustes(titulo: String, modifier: Modifier = Modifier, filas: List<@Composable () -> Unit>) {
    Column(modifier) {
        Text(
            titulo.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = ApioColors.apio,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 8.dp),
        )
        Surface(
            shape = ApioShapes.tarjeta,
            color = ApioColors.surface,
            border = BorderStroke(1.dp, ApioColors.line),
        ) {
            Column {
                filas.forEachIndexed { indice, fila ->
                    if (indice > 0) HorizontalDivider(Modifier.padding(start = 66.dp), color = ApioColors.line)
                    fila()
                }
            }
        }
    }
}
