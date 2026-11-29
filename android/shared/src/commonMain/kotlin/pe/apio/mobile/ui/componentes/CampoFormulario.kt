package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/** Estado visual de un [CampoFormulario] (reporte prehospitalario por voz). */
enum class EstadoCampo { COMPLETADO, NUEVO, PENDIENTE, VACIO }

/**
 * Celda de la cuadrícula 2x4 del reporte de voz: completado (check apio),
 * nuevo (borde amber, recien llegado), pendiente (borde punteado mint) o
 * vacío (sin tocar todavía). El valor también se puede editar a mano.
 */
@Composable
fun CampoFormulario(
    etiqueta: String,
    valor: String,
    estado: EstadoCampo,
    onValorCambia: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (estado) {
        EstadoCampo.PENDIENTE -> {
            Surface(
                modifier = modifier.fillMaxWidth().drawBehind {
                    drawRoundRect(
                        color = ApioColors.mint,
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(
                            width = 1.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                        ),
                    )
                },
                shape = ApioShapes.tarjetaMedia,
                color = ApioColors.surface,
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(etiqueta, style = MaterialTheme.typography.labelSmall, color = ApioColors.muted)
                    Text("Pendiente", style = MaterialTheme.typography.bodyMedium, color = ApioColors.mint)
                }
            }
        }
        else -> {
            val colorBorde = when (estado) {
                EstadoCampo.COMPLETADO -> ApioColors.apio
                EstadoCampo.NUEVO -> ApioColors.amber
                else -> ApioColors.line
            }
            OutlinedTextField(
                value = valor,
                onValueChange = onValorCambia,
                modifier = modifier.fillMaxWidth(),
                label = { Text(etiqueta, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                trailingIcon = if (estado == EstadoCampo.COMPLETADO) {
                    { Icon(pe.apio.mobile.ui.IconosApio.Check, contentDescription = null, tint = ApioColors.apio) }
                } else {
                    null
                },
                singleLine = true,
                shape = ApioShapes.tarjetaMedia,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colorBorde,
                    unfocusedBorderColor = colorBorde,
                    focusedTextColor = ApioColors.texto,
                    unfocusedTextColor = ApioColors.texto,
                    focusedLabelColor = colorBorde,
                    unfocusedLabelColor = ApioColors.muted,
                    cursorColor = ApioColors.apio,
                ),
            )
        }
    }
}
