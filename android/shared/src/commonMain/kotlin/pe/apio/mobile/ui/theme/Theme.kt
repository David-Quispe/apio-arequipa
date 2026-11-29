package pe.apio.mobile.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// APIO es solo modo oscuro (ver spec de rediseno): un unico ColorScheme,
// sin variante clara. Los roles de M3 que no tienen un equivalente directo
// en los tokens de Figma se aproximan con el tono mas parecido.
private val EsquemaApio = darkColorScheme(
    primary = Apio,
    onPrimary = Forest,
    primaryContainer = ApioDim,
    onPrimaryContainer = Forest,
    secondary = Mint,
    onSecondary = Forest,
    secondaryContainer = Mint.copy(alpha = 0.18f),
    onSecondaryContainer = Mint,
    tertiary = Amber,
    onTertiary = Forest,
    tertiaryContainer = Amber.copy(alpha = 0.18f),
    onTertiaryContainer = Amber,
    error = Danger,
    onError = Forest,
    errorContainer = Danger.copy(alpha = 0.18f),
    onErrorContainer = Danger,
    background = Forest,
    onBackground = TextoApio,
    surface = Forest,
    onSurface = TextoApio,
    surfaceVariant = SurfaceHi,
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = Line,
    surfaceContainerLowest = Forest,
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHi,
    surfaceContainerHighest = SurfaceHi,
)

/**
 * Jerarquia tipografica del rediseno: Bricolage Grotesque (titulos, ETA,
 * cifras, botones principales) y Manrope (cuerpo, etiquetas, chips). Las
 * familias se resuelven por plataforma -- ver Fuentes.kt/Fuentes.android.kt.
 */
private fun tipografiaApio(): Typography {
    val base = Typography()
    fun TextStyle.titulo(peso: FontWeight = FontWeight.Bold) = copy(fontFamily = FamiliaTitulos, fontWeight = peso)
    fun TextStyle.cuerpo(peso: FontWeight = FontWeight.Normal) = copy(fontFamily = FamiliaCuerpo, fontWeight = peso)
    return Typography(
        displayLarge = base.displayLarge.titulo(FontWeight.ExtraBold),
        displayMedium = base.displayMedium.titulo(FontWeight.ExtraBold).copy(fontSize = 52.sp, lineHeight = 56.sp),
        displaySmall = base.displaySmall.titulo(FontWeight.ExtraBold),
        headlineLarge = base.headlineLarge.titulo(),
        headlineMedium = base.headlineMedium.titulo(),
        headlineSmall = base.headlineSmall.titulo(),
        titleLarge = base.titleLarge.titulo(FontWeight.SemiBold),
        titleMedium = base.titleMedium.cuerpo(FontWeight.SemiBold),
        titleSmall = base.titleSmall.cuerpo(FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.cuerpo(),
        bodyMedium = base.bodyMedium.cuerpo(),
        bodySmall = base.bodySmall.cuerpo(),
        labelLarge = base.labelLarge.cuerpo(FontWeight.SemiBold).copy(letterSpacing = 0.6.sp),
        labelMedium = base.labelMedium.cuerpo(FontWeight.Medium),
        labelSmall = base.labelSmall.cuerpo(FontWeight.Medium),
    )
}

private val TipografiaApio by lazy { tipografiaApio() }

/**
 * Tema Material 3 de APIO. La app es solo modo oscuro: [oscuro] se deja
 * como parametro (con default true) por compatibilidad con quien ya llama
 * a `ApioTheme(oscuro = ...)`, pero no cambia nada -- siempre se pinta con
 * [EsquemaApio].
 */
@Composable
fun ApioTheme(
    oscuro: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = EsquemaApio,
        typography = TipografiaApio,
        content = content,
    )
}

internal fun Color.conAlfa(alfa: Float): Color = copy(alpha = alfa)
