package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pe.apio.mobile.mapa.ProximaManiobra
import pe.apio.mobile.mapa.TipoManiobra
import pe.apio.mobile.mapa.textoDistanciaManiobra
import pe.apio.mobile.mapa.textoManiobra
import pe.apio.mobile.ui.IconosApio

/**
 * Indicacion de giro del modo conduccion, arriba de la pantalla como en los
 * navegadores: flecha grande, distancia en grande (lo primero que se lee de
 * un vistazo) y el texto del giro debajo.
 */
@Composable
fun BannerManiobra(maniobra: ProximaManiobra, modifier: Modifier = Modifier) {
    val distancia = textoDistanciaManiobra(maniobra.distanciaM)
    val texto = textoManiobra(maniobra.tipo)
    Surface(
        modifier = modifier.semantics { contentDescription = "En $distancia, $texto" },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Row(Modifier.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (maniobra.tipo == TipoManiobra.LLEGADA) {
                Icon(IconosApio.Hospital, contentDescription = null, modifier = Modifier.size(44.dp))
            } else {
                FlechaGiro(maniobra.tipo, MaterialTheme.colorScheme.onPrimary, Modifier.size(44.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(distancia, style = MaterialTheme.typography.headlineMedium)
                Text(texto, style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

/** Grados que se gira la flecha (0 = recto hacia arriba). */
private fun anguloFlecha(tipo: TipoManiobra): Float = when (tipo) {
    TipoManiobra.LIGERO_DERECHA -> 40f
    TipoManiobra.DERECHA -> 90f
    TipoManiobra.CERRADO_DERECHA -> 135f
    TipoManiobra.LIGERO_IZQUIERDA -> -40f
    TipoManiobra.IZQUIERDA -> -90f
    TipoManiobra.CERRADO_IZQUIERDA -> -135f
    TipoManiobra.RETORNO -> 180f
    TipoManiobra.LLEGADA -> 0f
}

/** Flecha dibujada a mano (no hay iconos de giro en IconosApio): un tallo
 * que sale de abajo y una punta que apunta hacia donde se dobla. */
@Composable
private fun FlechaGiro(tipo: TipoManiobra, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.rotate(anguloFlecha(tipo))) {
        val w = size.width
        val h = size.height
        val grosor = w * 0.14f
        val trazo = Stroke(width = grosor, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(color, Offset(w / 2, h * 0.88f), Offset(w / 2, h * 0.2f), strokeWidth = grosor, cap = StrokeCap.Round)
        val punta = Path().apply {
            moveTo(w * 0.22f, h * 0.44f)
            lineTo(w / 2, h * 0.14f)
            lineTo(w * 0.78f, h * 0.44f)
        }
        drawPath(punta, color, style = trazo)
    }
}
