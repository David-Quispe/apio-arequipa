package pe.apio.mobile.ui.theme

import androidx.compose.ui.graphics.Color

// Paleta "naturaleza" (salvia, crema, cafe y durazno), la misma de la web de la
// central. Solo modo claro. Los nombres vienen de la paleta anterior: Forest es
// el color de fondo y Apio el color principal.

val Forest = Color(0xFFF7F3E8)
val Surface = Color(0xFFFFFCF4)
val SurfaceHi = Color(0xFFEEF0E2)
val Line = Color(0xFFD5DCC4)
val Apio = Color(0xFF4F6F52)
val ApioDim = Color(0xFF6F9283)
val Mint = Color(0xFF5F8575)
val TextoApio = Color(0xFF34402F)
val Muted = Color(0xFF667060)
val Danger = Color(0xFFC0553F)
val Amber = Color(0xFFA96F27)
val Ok = Color(0xFF4F8455)

/**
 * Tokens que no tienen equivalente directo en [androidx.compose.material3.ColorScheme]
 * (apioDim, mint, ok, line) o que se usan tal cual, sin pasar por los roles
 * semanticos de M3 (ej. un chip de privilegio legal siempre es mint, sin
 * importar el surface de abajo). Unico objeto porque la app es solo modo
 * claro: no hace falta un CompositionLocal con variante clara.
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
