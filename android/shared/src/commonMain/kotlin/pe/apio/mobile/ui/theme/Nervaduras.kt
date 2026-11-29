package pe.apio.mobile.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.sin

/**
 * Motivo de fondo propio: "nervaduras de apio", unas ~16 curvas verticales
 * tenues (como las de una hoja) detras del contenido. Se usa en Login,
 * Hospitales y la cabecera de Perfil (ver spec de diseno). Puramente
 * decorativo -- no reacciona a nada, por eso no es parte de ningun
 * componente interactivo.
 */
@Composable
fun FondoNervaduras(modifier: Modifier = Modifier, cantidad: Int = 16) {
    Canvas(modifier) {
        val ancho = size.width
        val alto = size.height
        val paso = ancho / (cantidad + 1)
        for (i in 1..cantidad) {
            val x0 = paso * i
            // cada nervadura ondula un poco distinto para que no se vea repetida
            val amplitud = ancho * 0.015f * (1 + (i % 3))
            val fase = i * 0.7f
            val opacidad = 0.05f + 0.05f * ((i % 2))
            val trazo = androidx.compose.ui.graphics.Path().apply {
                moveTo(x0, -alto * 0.05f)
                val pasos = 24
                for (p in 1..pasos) {
                    val t = p / pasos.toFloat()
                    val y = -alto * 0.05f + (alto * 1.1f) * t
                    val x = x0 + amplitud * sin(t * 3.1416f * 2 + fase)
                    lineTo(x, y)
                }
            }
            drawPath(
                path = trazo,
                color = Apio.copy(alpha = opacidad),
                style = Stroke(width = 1.4f, cap = StrokeCap.Round),
            )
        }
    }
}

/** Caja con [FondoNervaduras] detras del [contenido], mismo tamano. */
@Composable
fun ConNervaduras(modifier: Modifier = Modifier, cantidad: Int = 16, contenido: @Composable () -> Unit) {
    Box(modifier) {
        FondoNervaduras(modifier = Modifier.fillMaxSize(), cantidad = cantidad)
        contenido()
    }
}
