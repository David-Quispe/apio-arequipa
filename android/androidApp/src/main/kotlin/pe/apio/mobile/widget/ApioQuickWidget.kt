package pe.apio.mobile.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.color.ColorProviders
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders as ColorProvidersM3
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import pe.apio.mobile.MainActivity
import pe.apio.mobile.R
import pe.apio.mobile.ui.theme.Apio
import pe.apio.mobile.ui.theme.ApioDim
import pe.apio.mobile.ui.theme.Forest
import pe.apio.mobile.ui.theme.Line
import pe.apio.mobile.ui.theme.SurfaceHi
import pe.apio.mobile.ui.theme.TextoApio

/** Extras del Intent que lee MainActivity para saber que accion disparo el
 * widget (ver MainActivity.kt): Glance pone cada ActionParameters.Key como
 * extra del Intent con ese mismo nombre literal. */
val ClaveDestinoWidget = ActionParameters.Key<String>("destino_nombre")
val ClaveAbrirHospitalesWidget = ActionParameters.Key<Boolean>("abrir_hospitales")

// Breakpoints de SizeMode.Responsive: deben calzar con los limites del
// appwidget-provider (apio_quick_widget_info.xml) para que cualquier tamano
// que el launcher le de al widget caiga dentro de uno de estos tres.
private val TamanoPequeno = DpSize(120.dp, 48.dp)
private val TamanoMediano = DpSize(230.dp, 105.dp)
private val TamanoGrande = DpSize(230.dp, 180.dp)

// Paleta propia de APIO (shared/ui/theme/Color.kt), solo modo oscuro: se usa
// igual para el respaldo "claro" y "oscuro" de GlanceTheme en dispositivos
// sin color dinamico (API < 31), para que el widget se vea consistente con
// el resto de la app. En API 31+ se usa GlanceTheme.colors (color dinamico
// del fondo de pantalla), que si cambia con el tema del sistema.
private val EsquemaOscuroWidget = darkColorScheme(
    primary = Apio,
    onPrimary = Forest,
    primaryContainer = ApioDim,
    onPrimaryContainer = Forest,
    background = Forest,
    onBackground = TextoApio,
    surface = SurfaceHi,
    onSurface = TextoApio,
    outline = Line,
)
private val ColoresWidgetRespaldo: ColorProviders = ColorProvidersM3(light = EsquemaOscuroWidget, dark = EsquemaOscuroWidget)

/**
 * Widget "APIO Rapido": accesos directos para iniciar o repetir una ruta de
 * ambulancia sin abrir la app, con el trafico del corredor piloto en vivo.
 * SizeMode.Responsive dibuja un Composable distinto segun el tamano que el
 * usuario le dio en el launcher (ver Contenido Pequeno/Mediano/Grande).
 */
class ApioQuickWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(TamanoPequeno, TamanoMediano, TamanoGrande))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val datos = ApioWidgetRepository(context).obtenerDatos()
        val coloresDinamicos = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        provideContent {
            GlanceTheme(colors = if (coloresDinamicos) GlanceTheme.colors else ColoresWidgetRespaldo) {
                when (LocalSize.current) {
                    TamanoPequeno -> ContenidoPequeno()
                    TamanoGrande -> ContenidoGrande(datos)
                    else -> ContenidoMediano(datos)
                }
            }
        }
    }
}

// La version de Glance en libs.versions.toml (1.1.1) solo trae el overload
// de actionStartActivity que recibe un Intent armado a mano (no el azucar
// generico actionStartActivity<Activity>()), por eso se construye aca con
// LocalContext.current y se le suma NEW_TASK (el widget abre la Activity
// desde fuera de cualquier tarea de la app).
@Composable
private fun accionNuevaRuta(): Action {
    val contexto = LocalContext.current
    val intent = Intent(contexto, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return actionStartActivity(intent, actionParametersOf(ClaveAbrirHospitalesWidget to true))
}

@Composable
private fun accionRepetirRuta(destino: String): Action {
    val contexto = LocalContext.current
    val intent = Intent(contexto, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return actionStartActivity(intent, actionParametersOf(ClaveDestinoWidget to destino))
}

@Composable
private fun ContenidoPequeno() {
    val contexto = LocalContext.current
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.primary)
            .cornerRadius(20.dp)
            .clickable(accionNuevaRuta())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_ambulancia),
            contentDescription = contexto.getString(R.string.widget_apio_rapido_label),
            modifier = GlanceModifier.size(24.dp),
        )
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = contexto.getString(R.string.widget_nueva_ruta),
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp),
        )
    }
}

@Composable
private fun ContenidoMediano(datos: ApioWidgetData) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.background)
            .cornerRadius(20.dp)
            .padding(14.dp),
    ) {
        EncabezadoWidget(datos.trafico)
        Spacer(GlanceModifier.defaultWeight())
        UltimaRutaTexto(datos.ultimaRuta)
        Spacer(GlanceModifier.height(10.dp))
        FilaBotones(datos.ultimaRuta)
    }
}

@Composable
private fun ContenidoGrande(datos: ApioWidgetData) {
    val contexto = LocalContext.current
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.background)
            .cornerRadius(20.dp)
            .padding(14.dp),
    ) {
        EncabezadoWidget(datos.trafico)
        Spacer(GlanceModifier.height(8.dp))
        UltimaRutaTexto(datos.ultimaRuta)
        if (datos.ultimasRutas.isNotEmpty()) {
            Spacer(GlanceModifier.height(10.dp))
            Text(
                text = contexto.getString(R.string.widget_ultimas_rutas),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
            )
            Column(modifier = GlanceModifier.defaultWeight()) {
                datos.ultimasRutas.forEach { item -> FilaAccesoRapido(item) }
            }
        } else {
            Spacer(GlanceModifier.defaultWeight())
        }
        Spacer(GlanceModifier.height(10.dp))
        FilaBotones(datos.ultimaRuta)
    }
}

@Composable
private fun EncabezadoWidget(trafico: TraficoWidgetEstado) {
    val contexto = LocalContext.current
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_ambulancia),
            contentDescription = null,
            modifier = GlanceModifier.size(26.dp),
        )
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = contexto.getString(R.string.widget_apio_rapido_label),
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            text = contexto.getString(R.string.widget_trafico_prefijo, trafico.etiqueta),
            maxLines = 1,
            style = TextStyle(color = ColorProvider(trafico.color), fontWeight = FontWeight.Medium, fontSize = 11.sp),
        )
    }
}

@Composable
private fun UltimaRutaTexto(ultimaRuta: RutaWidgetItem?) {
    val contexto = LocalContext.current
    if (ultimaRuta == null) {
        Box(modifier = GlanceModifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Text(
                text = contexto.getString(R.string.widget_sin_rutas),
                style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
            )
        }
        return
    }
    Column {
        Text(
            text = ultimaRuta.destino,
            maxLines = 2,
            style = TextStyle(color = GlanceTheme.colors.onBackground, fontWeight = FontWeight.Medium, fontSize = 14.sp),
        )
        Text(
            text = contexto.getString(R.string.widget_eta_formato, ultimaRuta.etaTexto),
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 12.sp),
        )
    }
}

@Composable
private fun FilaAccesoRapido(item: RutaWidgetItem) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(36.dp)
            .clickable(accionRepetirRuta(item.destino))
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(R.drawable.ic_widget_ambulancia),
            contentDescription = null,
            modifier = GlanceModifier.size(16.dp),
        )
        Spacer(GlanceModifier.width(8.dp))
        Text(
            text = item.destino,
            maxLines = 1,
            style = TextStyle(color = GlanceTheme.colors.onBackground, fontSize = 12.sp),
            modifier = GlanceModifier.defaultWeight(),
        )
        Text(
            text = item.etaTexto,
            style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 11.sp),
        )
    }
}

@Composable
private fun FilaBotones(ultimaRuta: RutaWidgetItem?) {
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        BotonWidget(
            textoId = R.string.widget_nueva_ruta,
            accion = accionNuevaRuta(),
            contenedor = GlanceTheme.colors.primaryContainer,
            contenido = GlanceTheme.colors.onPrimaryContainer,
            modifier = GlanceModifier.defaultWeight(),
        )
        if (ultimaRuta != null) {
            Spacer(GlanceModifier.width(8.dp))
            BotonWidget(
                textoId = R.string.widget_repetir_ultima,
                accion = accionRepetirRuta(ultimaRuta.destino),
                contenedor = GlanceTheme.colors.primary,
                contenido = GlanceTheme.colors.onPrimary,
                modifier = GlanceModifier.defaultWeight(),
            )
        }
    }
}

/** Boton del widget: altura fija de 48dp (area tactil minima recomendada) y
 * esquinas redondeadas propias (el contenedor del widget completo ya usa el
 * radio del sistema via appWidgetBackground en ContenidoPequeno/Mediano/Grande). */
@Composable
private fun BotonWidget(
    textoId: Int,
    accion: Action,
    contenedor: ColorProvider,
    contenido: ColorProvider,
    modifier: GlanceModifier = GlanceModifier,
) {
    val contexto = LocalContext.current
    Box(
        modifier = modifier
            .height(48.dp)
            .background(contenedor)
            .cornerRadius(14.dp)
            .clickable(accion),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = contexto.getString(textoId),
            maxLines = 1,
            style = TextStyle(color = contenido, fontWeight = FontWeight.Medium, fontSize = 13.sp),
        )
    }
}
