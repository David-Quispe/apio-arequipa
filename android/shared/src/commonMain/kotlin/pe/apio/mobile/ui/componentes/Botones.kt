package pe.apio.mobile.ui.componentes

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

/** Escala sutil al presionar (0.96x), igual para los dos botones de abajo:
 * sin esto el toque se siente "plano" porque el color no cambia de golpe. */
@Composable
private fun escalaAlPresionar(interacciones: androidx.compose.foundation.interaction.InteractionSource): Float {
    val presionado by interacciones.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (presionado) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "escalaBoton",
    )
    return escala
}

/**
 * Botón primario del rediseño: relleno apio, texto forest en mayúsculas con
 * letter-spacing (ver spec). Para "INICIAR RUTA", "INGRESAR",
 * "ENVIAR AL HOSPITAL", "IR AHORA".
 */
@Composable
fun ApioButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    icono: @Composable (() -> Unit)? = null,
) {
    val interacciones = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interacciones)
    Button(
        onClick = onClick,
        enabled = habilitado,
        interactionSource = interacciones,
        modifier = modifier.height(56.dp).scale(escala),
        shape = ApioShapes.boton,
        colors = ButtonDefaults.buttonColors(
            containerColor = ApioColors.apio,
            contentColor = ApioColors.forest,
            disabledContainerColor = ApioColors.apio.copy(alpha = 0.35f),
            disabledContentColor = ApioColors.forest.copy(alpha = 0.6f),
        ),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        icono?.invoke()
        Text(texto.uppercase(), fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
    }
}

/** Botón secundario: borde mint, fondo transparente. */
@Composable
fun ApioButtonSecundario(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    icono: @Composable (() -> Unit)? = null,
) {
    val interacciones = remember { MutableInteractionSource() }
    val escala = escalaAlPresionar(interacciones)
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        interactionSource = interacciones,
        modifier = modifier.height(56.dp).scale(escala),
        shape = ApioShapes.boton,
        border = BorderStroke(1.5.dp, ApioColors.mint.copy(alpha = if (habilitado) 1f else 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ApioColors.mint),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        icono?.invoke()
        Text(texto, fontWeight = FontWeight.SemiBold)
    }
}
