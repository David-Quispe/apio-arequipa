package pe.apio.mobile.ui.pantallas

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.apio.mobile.ui.HaloPulsante
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioLogo
import pe.apio.mobile.ui.theme.AzulBienvenidaAbajo
import pe.apio.mobile.ui.theme.AzulBienvenidaArriba

/**
 * Pantalla de bienvenida que se ve un par de segundos al abrir la app: el
 * logo entra con un rebote y aparece el nombre. [App] la desvanece sobre el
 * mapa ya cargado.
 */
@Composable
fun PantallaBienvenida(modifier: Modifier = Modifier) {
    val emblema = remember { Animatable(0f) }
    val titulo = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            emblema.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
        launch {
            delay(400)
            titulo.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(AzulBienvenidaArriba, AzulBienvenidaAbajo)))
            // se queda con los toques: nada de lo de abajo se puede tocar todavia
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(184.dp), contentAlignment = Alignment.Center) {
                HaloPulsante(ApioColors.apio, Modifier.fillMaxSize())
                Icon(
                    ApioLogo,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier
                        .size(108.dp)
                        .graphicsLayer {
                            scaleX = emblema.value
                            scaleY = emblema.value
                        },
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(
                Modifier.graphicsLayer {
                    alpha = titulo.value
                    translationY = (1f - titulo.value) * 24.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "APIO",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 8.sp,
                    color = ApioColors.apio,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Rutas rápidas para ambulancias · Arequipa",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ApioColors.texto.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
            }
        }
    }
}
