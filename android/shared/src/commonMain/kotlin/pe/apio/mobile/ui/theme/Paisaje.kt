package pe.apio.mobile.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

private val Cielo = Color(0xFFDCEBE4)
private val Salvia = Color(0xFFA9BFA3)
private val Oliva = Color(0xFF8A9A5B)
private val Montana = Color(0xFF9DB4AA)
private val PinoClaro = Color(0xFF5E8062)
private val Arena = Color(0xFFF1DFBE)
private val Nieve = Color(0xFFFFFDF6)
private val Cafe = Color(0xFF8B6B4A)

/** El Misti, lomas y pinos: el mismo paisaje de la web de la central. */
@Composable
fun PaisajeApio(modifier: Modifier = Modifier) {
    Canvas(modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        drawRect(Cielo)
        drawCircle(Arena, radius = h * 0.11f, center = Offset(w * 0.84f, h * 0.25f))
        nube(w * 0.12f, h * 0.30f, h * 0.075f)
        nube(w * 0.62f, h * 0.18f, h * 0.055f)

        // el Misti con su nieve
        drawPath(Path().apply {
            moveTo(w * 0.28f, h * 0.86f); lineTo(w * 0.52f, h * 0.24f); lineTo(w * 0.78f, h * 0.86f); close()
        }, Montana)
        drawPath(Path().apply {
            moveTo(w * 0.472f, h * 0.364f); lineTo(w * 0.52f, h * 0.24f); lineTo(w * 0.572f, h * 0.364f)
            lineTo(w * 0.545f, h * 0.34f); lineTo(w * 0.522f, h * 0.40f); lineTo(w * 0.498f, h * 0.34f); close()
        }, Nieve)

        loma(Salvia, 0.74f, 0.62f)
        loma(Oliva, 0.88f, 0.80f)
        pino(w * 0.08f, h * 0.90f, h * 0.38f, Apio)
        pino(w * 0.17f, h * 0.92f, h * 0.27f, PinoClaro)
        pino(w * 0.80f, h * 0.86f, h * 0.42f, Apio)
        pino(w * 0.90f, h * 0.90f, h * 0.52f, PinoClaro)
        pino(w * 0.97f, h * 0.88f, h * 0.34f, Apio)
        drawRect(Arena, topLeft = Offset(0f, h * 0.93f), size = Size(w, h * 0.025f))
    }
}

private fun DrawScope.nube(x: Float, y: Float, r: Float) {
    drawCircle(Nieve, radius = r, center = Offset(x, y))
    drawCircle(Nieve, radius = r * 1.35f, center = Offset(x + r * 1.3f, y - r * 0.6f))
    drawCircle(Nieve, radius = r * 1.05f, center = Offset(x + r * 2.7f, y))
    drawRoundRect(Nieve, topLeft = Offset(x, y), size = Size(r * 2.7f, r), cornerRadius = CornerRadius(r / 2))
}

private fun DrawScope.loma(color: Color, base: Float, cresta: Float) {
    val w = size.width
    val h = size.height
    drawPath(Path().apply {
        moveTo(0f, h * base)
        quadraticTo(w * 0.25f, h * cresta, w * 0.55f, h * base)
        quadraticTo(w * 0.80f, h * (base + 0.06f), w, h * cresta)
        lineTo(w, h); lineTo(0f, h); close()
    }, color)
}

private fun DrawScope.pino(x: Float, base: Float, alto: Float, color: Color) {
    val ancho = alto * 0.52f
    drawRect(Cafe, topLeft = Offset(x - alto * 0.025f, base - alto * 0.12f), size = Size(alto * 0.05f, alto * 0.12f))
    for (i in 0..2) {
        val cima = base - alto + i * alto * 0.2f
        val pie = base - alto * 0.55f + i * alto * 0.22f
        val medio = ancho * (0.28f + i * 0.11f)
        drawPath(Path().apply {
            moveTo(x, cima); lineTo(x + medio, pie); quadraticTo(x, pie - alto * 0.06f, x - medio, pie); close()
        }, color)
    }
}
