package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes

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
    Button(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier.height(56.dp),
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
    OutlinedButton(
        onClick = onClick,
        enabled = habilitado,
        modifier = modifier.height(56.dp),
        shape = ApioShapes.boton,
        border = BorderStroke(1.5.dp, ApioColors.mint.copy(alpha = if (habilitado) 1f else 0.4f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ApioColors.mint),
        contentPadding = PaddingValues(horizontal = 20.dp),
    ) {
        icono?.invoke()
        Text(texto, fontWeight = FontWeight.SemiBold)
    }
}
