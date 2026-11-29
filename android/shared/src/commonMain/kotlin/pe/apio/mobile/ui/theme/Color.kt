package pe.apio.mobile.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta del rediseno M3 (solo modo oscuro) -- ver spec de Figma "APIO -
// Tokens" (5:2). Mapeada al ColorScheme de Material 3 en Theme.kt; los
// extras que no tienen slot en M3 (apioDim, mint, ok) viven en [ApioColors].

val Forest = Color(0xFF07130D)
val Surface = Color(0xFF0E1F16)
val SurfaceHi = Color(0xFF15291D)
val Line = Color(0xFF24402F)
val Apio = Color(0xFFB6E36B)
val ApioDim = Color(0xFF7FB23E)
val Mint = Color(0xFF5FE3B0)
val TextoApio = Color(0xFFEAF5E4)
val Muted = Color(0xFF8FA895)
val Danger = Color(0xFFFF5B4A)
val Amber = Color(0xFFFFB547)
val Ok = Color(0xFF3DDC84)

/**
 * Tokens que no tienen equivalente directo en [androidx.compose.material3.ColorScheme]
 * (apioDim, mint, ok, line) o que se usan tal cual, sin pasar por los roles
 * semanticos de M3 (ej. un chip de privilegio legal siempre es mint, sin
 * importar el surface de abajo). Unico objeto porque la app es solo modo
 * oscuro: no hace falta un CompositionLocal con variante clara.
 */
object ApioColors {
    val forest = Forest
    val surface = Surface
    val surfaceHi = SurfaceHi
    val line = Line
    val apio = Apio
    val apioDim = ApioDim
    val mint = Mint
    val texto = TextoApio
    val muted = Muted
    val danger = Danger
    val amber = Amber
    val ok = Ok
}

// ---- Compatibilidad: nombres que ya usaban las pantallas existentes ----
// (trafico/riesgo/historial). Se re-apuntan a los tokens nuevos para no
// tener que tocar cada sitio que los usaba.
val ApioVerde = Ok
val ApioAmbar = Amber
val ApioRojoAlerta = Danger
val ApioGrisSinDatos = Muted

// ---- Pantalla de bienvenida ----
val AzulBienvenidaArriba = SurfaceHi
val AzulBienvenidaAbajo = Forest
