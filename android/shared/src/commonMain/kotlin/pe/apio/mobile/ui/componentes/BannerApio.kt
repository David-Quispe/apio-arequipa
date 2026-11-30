package pe.apio.mobile.ui.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.theme.ApioShapes
import pe.apio.mobile.ui.theme.PaisajeApio

/** Cabecera con paisaje, igual que el banner de la web de la central. */
@Composable
fun BannerApio(titulo: String, detalle: String, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(150.dp).clip(ApioShapes.tarjeta)) {
        PaisajeApio(Modifier.matchParentSize())
        Column(Modifier.padding(16.dp).fillMaxWidth(0.75f)) {
            Text(titulo, style = MaterialTheme.typography.titleLarge, maxLines = 2)
            Text(detalle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
