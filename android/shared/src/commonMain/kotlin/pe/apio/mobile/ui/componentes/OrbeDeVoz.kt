package pe.apio.mobile.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.theme.ApioColors

/**
 * Orbe de voz del reporte prehospitalario: círculos concéntricos mint con
 * opacidad creciente y un núcleo con el ícono de micrófono. [nivel] (0f..1f)
 * agranda el pulso cuando hay sonido; sin una señal real de amplitud del
 * motor de voz, [escuchando] simplemente anima un pulso parejo (ver
 * GeminiLiveEngine -- la Live API no expone el nivel de audio del
 * micrófono, solo texto/transcripción).
 */
@Composable
fun OrbeDeVoz(escuchando: Boolean, modifier: Modifier = Modifier, nivel: Float = 0f) {
    val transicion = rememberInfiniteTransition(label = "orbe")
    val pulso by transicion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulsoOrbe",
    )
    val escala = if (escuchando) 1f + pulso * 0.12f + nivel * 0.15f else 1f

    Box(modifier.size(220.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(220.dp)) {
            val radioBase = size.minDimension / 2f
            listOf(0.06f to 1f, 0.1f to 0.82f, 0.18f to 0.62f).forEach { (alfa, proporcion) ->
                drawCircle(
                    color = ApioColors.mint.copy(alpha = alfa),
                    radius = radioBase * proporcion * (if (escuchando) escala else 1f),
                )
            }
        }
        Box(
            Modifier.size(84.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(84.dp)) {
                drawCircle(color = ApioColors.mint, radius = size.minDimension / 2f)
            }
            Icon(
                IconosApio.Microfono,
                contentDescription = null,
                tint = ApioColors.forest,
                modifier = Modifier.size(34.dp),
            )
        }
    }
}
