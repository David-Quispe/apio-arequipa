package pe.apio.mobile.ui.pantallas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import pe.apio.mobile.ia.NivelRiesgo
import pe.apio.mobile.mapa.MapaApio
import pe.apio.mobile.mapa.ProximaManiobra
import pe.apio.mobile.mapa.TipoManiobra
import pe.apio.mobile.mapa.calcularManiobras
import pe.apio.mobile.mapa.proximaManiobra
import pe.apio.mobile.mapa.textoDistanciaManiobra
import pe.apio.mobile.mapa.textoManiobra
import pe.apio.mobile.ui.componentes.BannerManiobra
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.plataforma.MantenerPantallaEncendida
import pe.apio.mobile.plataforma.rememberLocutor
import pe.apio.mobile.ui.EstadoPantalla
import pe.apio.mobile.ui.HojaRuta
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.viewmodel.MapaUiState

// Avisos de voz de cada giro: uno con anticipacion y otro en la esquina.
private const val DISTANCIA_PREAVISO_GIRO_M = 320.0
private const val DISTANCIA_AVISO_GIRO_M = 60.0

// Cuanto dura en pantalla un aviso del modo conduccion antes de cerrarse solo.
private const val DURACION_ALERTA_MS = 5_000L
// El aviso de llegada se queda un poco mas
private const val DURACION_LLEGADA_MS = 7_000L

/** Aviso corto del modo conduccion (cambio de riesgo / trafico / llegada). */
private data class AlertaConduccion(val texto: String, val grave: Boolean, val llegada: Boolean = false)

/** El aviso que corresponde al pasar de un nivel de riesgo a otro; null si
 * no vale la pena distraer a quien maneja. */
private fun alertaPorRiesgo(anterior: NivelRiesgo?, actual: NivelRiesgo): AlertaConduccion? = when {
    actual == NivelRiesgo.ALTO ->
        AlertaConduccion("Riesgo de demora alto: tráfico fuerte en la ruta", grave = true)
    // al empezar a navegar solo se avisa si el riesgo es alto
    anterior == null -> null
    actual.ordinal > anterior.ordinal ->
        AlertaConduccion("El tráfico aumentó: riesgo de demora moderado", grave = false)
    actual == NivelRiesgo.MEDIO ->
        AlertaConduccion("El tráfico mejoró: riesgo de demora moderado", grave = false)
    else -> AlertaConduccion("El tráfico mejoró: riesgo de demora bajo", grave = false)
}

/**
 * Pantalla "01 · Mapa — Ruta sugerida" del diseno de Figma: mapa a pantalla
 * completa, buscador arriba, FAB de ubicacion y la hoja de ruta abajo. Recibe
 * el estado ya listo del ViewModel y solo reenvia eventos.
 *
 * Con ruta activa y GPS real entra en modo conduccion: se ocultan el buscador
 * y los filtros, la hoja se compacta (ETA grande + "Terminar") y los cambios
 * de riesgo se avisan arriba con una tarjeta que se cierra sola.
 * [temaOscuro] elige el estilo nocturno del mapa.
 */
@Composable
fun PantallaMapa(
    uiState: MapaUiState,
    hospitales: List<Hospital>,
    seguimientoActivo: Boolean,
    onToggleSeguimiento: () -> Unit,
    onTapMapa: (LatLon) -> Unit,
    onTapHospital: (Hospital) -> Unit,
    onCerrarRuta: () -> Unit,
    onReintentar: (Hospital) -> Unit,
    onBuscar: () -> Unit,
    modifier: Modifier = Modifier,
    temaOscuro: Boolean = false,
    onLlegadaVista: () -> Unit = {},
    onToggleTrafico: () -> Unit = {},
    onAbrirReporteVoz: () -> Unit = {},
) {
    val ruta = (uiState.estado as? EstadoPantalla.Exito)?.ruta

    // Modo navegacion: hay una ruta y el GPS real esta moviendo la ambulancia.
    // El mapa pasa a camara inclinada que la sigue, como Google Maps.
    val modoNavegacion = ruta != null && seguimientoActivo
    // Pasa a false cuando el usuario arrastra el mapa para mirar otra zona;
    // el boton "Recentrar" lo devuelve a true.
    var siguiendoCamara by remember { mutableStateOf(true) }
    LaunchedEffect(modoNavegacion) { siguiendoCamara = true }

    // Navegando la pantalla no se apaga y los avisos tambien se dicen en voz
    // alta, para no tener que mirar el celular.
    MantenerPantallaEncendida(modoNavegacion)
    val locutor = rememberLocutor()
    LaunchedEffect(modoNavegacion) {
        if (modoNavegacion && ruta != null) {
            val minutos = kotlin.math.round(ruta.tiempoSConTrafico / 60).toInt().coerceAtLeast(1)
            locutor.decir("Ruta iniciada hacia ${ruta.destino.nombre}. Llegada estimada en $minutos minutos.")
        }
    }

    // Indicaciones de giro: se calculan una vez por ruta (la forma de la linea)
    // y la proxima se vuelve a medir con cada posicion del GPS.
    val maniobras = remember(ruta?.puntos) { ruta?.let { calcularManiobras(it.puntos) } ?: emptyList() }
    val proxima = if (modoNavegacion && ruta != null) {
        remember(maniobras, uiState.origen) { proximaManiobra(ruta.puntos, maniobras, uiState.origen) }
    } else {
        null
    }
    // Cada giro se anuncia dos veces: con anticipacion (~300 m) y al llegar a
    // la esquina. Se recuerda que ya se dijo para no repetirlo a cada segundo.
    val avisosDichos = remember(ruta?.destino?.nombre) { mutableSetOf<String>() }
    LaunchedEffect(proxima) {
        val p = proxima ?: return@LaunchedEffect
        if (p.tipo == TipoManiobra.LLEGADA) return@LaunchedEffect
        // ~10 m de precision: un recalculo de la ruta no cuenta como giro nuevo
        val clave = "${kotlin.math.round(p.punto.lat * 10_000)},${kotlin.math.round(p.punto.lon * 10_000)}"
        val texto = textoManiobra(p.tipo)
        when {
            p.distanciaM <= DISTANCIA_AVISO_GIRO_M && avisosDichos.add("$clave|ya") ->
                locutor.decir(texto)
            p.distanciaM in DISTANCIA_AVISO_GIRO_M..DISTANCIA_PREAVISO_GIRO_M && avisosDichos.add("$clave|antes") ->
                locutor.decir("En ${textoDistanciaManiobra(p.distanciaM).replace(" m", " metros")}, ${texto.lowercase()}")
        }
    }

    // Llegada al hospital (la detecta el ViewModel con el GPS real): se apaga
    // el seguimiento, se avisa y el aviso se cierra solo.
    val llegadaA = uiState.llegadaA
    LaunchedEffect(llegadaA) {
        if (llegadaA != null) {
            if (seguimientoActivo) onToggleSeguimiento()
            locutor.decir("Llegaste a $llegadaA. Traslado terminado.")
            delay(DURACION_LLEGADA_MS)
            onLlegadaVista()
        }
    }

    // Alto de la hoja inferior: el mapa lo usa para no dejar la ambulancia
    // ni la ruta escondidas detras de ella.
    var altoHojaPx by remember { mutableIntStateOf(0) }

    // Aviso discreto si fallan los tiles de trafico (sin red, sin clave
    // valida, cuota). mostrandoErrorTrafico evita encolar el mismo aviso
    // una y otra vez mientras el problema sigue (MapaApio puede llamar al
    // callback muchas veces por segundo).
    val snackbarTrafico = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    var mostrandoErrorTrafico by remember { mutableStateOf(false) }

    // Avisos del modo conduccion: aparecen cuando cambia el nivel de riesgo
    // (que sale del trafico en vivo) y se cierran solos.
    var alerta by remember { mutableStateOf<AlertaConduccion?>(null) }
    val nivelRiesgo = uiState.riesgo?.nivel
    val nivelVisto = remember { arrayOfNulls<NivelRiesgo>(1) }
    LaunchedEffect(modoNavegacion, nivelRiesgo) {
        val anterior = nivelVisto[0]
        nivelVisto[0] = if (modoNavegacion) nivelRiesgo else null
        if (!modoNavegacion) {
            alerta = null
        } else if (nivelRiesgo != null && nivelRiesgo != anterior) {
            alertaPorRiesgo(anterior, nivelRiesgo)?.let { alerta = it }
        }
    }
    LaunchedEffect(alerta) {
        val aviso = alerta
        if (aviso != null) {
            locutor.decir(aviso.texto)
            delay(DURACION_ALERTA_MS)
            alerta = null
        }
    }

    // Por defecto el mapa muestra solo los destinos con emergencia; "Todos"
    // suma los puestos y centros de salud de primer nivel (en gris).
    var verTodos by rememberSaveable { mutableStateOf(uiState.verTodosLosCentros) }
    val totalEmergencia = remember(hospitales) { hospitales.count { it.emergencia } }
    val hospitalesMapa = remember(hospitales, verTodos) {
        if (verTodos) hospitales else hospitales.filter { it.emergencia }
    }

    Box(modifier.fillMaxSize()) {
        MapaApio(
            modifier = Modifier.fillMaxSize(),
            origen = uiState.origen,
            rumbo = uiState.rumbo,
            hospitales = hospitalesMapa,
            rutaPuntos = ruta?.puntos ?: emptyList(),
            modoNavegacion = modoNavegacion,
            siguiendoCamara = siguiendoCamara,
            oscuro = temaOscuro,
            margenInferiorPx = altoHojaPx,
            traficoActivo = uiState.traficoActivo,
            tresDActivo = uiState.mapa3DActivo,
            // Navegando, la posicion la manda el GPS: un toque accidental en
            // el mapa no debe mover el origen ni borrar la ruta.
            onTapMapa = { punto -> if (!modoNavegacion) onTapMapa(punto) },
            onTapHospital = onTapHospital,
            onCamaraMovidaPorUsuario = { siguiendoCamara = false },
            onErrorTrafico = {
                if (!mostrandoErrorTrafico) {
                    mostrandoErrorTrafico = true
                    alcance.launch {
                        snackbarTrafico.showSnackbar("No se pudo cargar el tráfico en vivo")
                        mostrandoErrorTrafico = false
                    }
                }
            },
        )

        // Proximo giro, arriba (las alertas de abajo se dibujan encima de el)
        AnimatedVisibility(
            visible = proxima != null && llegadaA == null,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { alto -> -alto } + fadeIn(),
            exit = slideOutVertically { alto -> -alto } + fadeOut(),
        ) {
            val ultima = remember { arrayOfNulls<ProximaManiobra>(1) }
            if (proxima != null) ultima[0] = proxima
            ultima[0]?.let { maniobra ->
                BannerManiobra(
                    maniobra,
                    Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth(),
                )
            }
        }

        // Aviso de arriba (llegada, o cambios de riesgo mientras se maneja):
        // baja desde el borde y se va por donde vino, sin tapar la ruta.
        val avisoArriba = when {
            llegadaA != null -> AlertaConduccion("Llegaste a $llegadaA", grave = false, llegada = true)
            modoNavegacion -> alerta
            else -> null
        }
        // se recuerda el ultimo para que siga dibujado mientras se esconde
        val ultimoAviso = remember { arrayOfNulls<AlertaConduccion>(1) }
        if (avisoArriba != null) ultimoAviso[0] = avisoArriba
        AnimatedVisibility(
            visible = avisoArriba != null,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { alto -> -alto } + fadeIn(),
            exit = slideOutVertically { alto -> -alto } + fadeOut(),
        ) {
            ultimoAviso[0]?.let { aviso ->
                TarjetaAlerta(
                    aviso,
                    Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth(),
                )
            }
        }

        // Buscador y filtros: se esconden al manejar (menos distraccion)
        AnimatedVisibility(
            visible = !modoNavegacion && llegadaA == null,
            modifier = Modifier.align(Alignment.TopCenter),
            enter = slideInVertically { alto -> -alto / 2 } + fadeIn(),
            exit = slideOutVertically { alto -> -alto / 2 } + fadeOut(),
        ) {
        Column(
            Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth(),
        ) {
            BarraBusqueda(onClick = onBuscar, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChipCapa(
                    texto = "Con emergencia ($totalEmergencia)",
                    seleccionado = !verTodos,
                    onClick = { verTodos = false },
                )
                ChipCapa(
                    texto = "Todos (${hospitales.size})",
                    seleccionado = verTodos,
                    onClick = { verTodos = true },
                )
            }
        }
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            AnimatedVisibility(
                visible = modoNavegacion && !siguiendoCamara,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                // Grande a proposito: se toca manejando
                ExtendedFloatingActionButton(
                    onClick = { siguiendoCamara = true },
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .height(64.dp),
                    icon = { Icon(IconosApio.Navegacion, contentDescription = null) },
                    text = { Text("Recentrar", style = MaterialTheme.typography.titleMedium) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
            // En modo conduccion estos dos se esconden (el GPS se apaga con "Terminar")
            if (!modoNavegacion) Row(
                modifier = Modifier.align(Alignment.End).padding(end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FloatingActionButton(
                    onClick = onToggleTrafico,
                    containerColor = if (uiState.traficoActivo) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (uiState.traficoActivo) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                ) {
                    Icon(
                        IconosApio.Trafico,
                        contentDescription = if (uiState.traficoActivo) "Ocultar tráfico" else "Mostrar tráfico",
                    )
                }
                FloatingActionButton(
                    onClick = onToggleSeguimiento,
                    containerColor = if (seguimientoActivo) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (seguimientoActivo) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                ) {
                    Icon(
                        IconosApio.MiUbicacion,
                        contentDescription = if (seguimientoActivo) "Apagar GPS real" else "Usar GPS real",
                    )
                }
            }
            HojaRuta(
                estado = uiState.estado,
                riesgo = uiState.riesgo,
                recomendacion = uiState.recomendacion,
                trafico = uiState.trafico,
                seguimientoActivo = seguimientoActivo,
                onToggleSeguimiento = onToggleSeguimiento,
                onCerrar = onCerrarRuta,
                onReintentar = onReintentar,
                onVerHospitales = onBuscar,
                modifier = Modifier.onSizeChanged { altoHojaPx = it.height },
                modoNavegacion = modoNavegacion,
                // terminar el traslado: se apaga el GPS real y se cierra la ruta
                onTerminar = {
                    onToggleSeguimiento()
                    onCerrarRuta()
                },
                onAbrirReporteVoz = onAbrirReporteVoz,
                avisoContraflujo = uiState.avisoContraflujo,
                avisoCruceRojo = uiState.avisoCruceRojo,
            )
        }

        // Aviso discreto de "sin tráfico en vivo": por encima de los FAB,
        // para no quedar tapado por la hoja de ruta.
        SnackbarHost(
            snackbarTrafico,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 96.dp),
        ) { datos ->
            Snackbar(Modifier.padding(horizontal = 16.dp)) { Text(datos.visuals.message) }
        }
    }
}

/** Aviso temporal del modo conduccion (se cierra solo, ver [DURACION_ALERTA_MS]). */
@Composable
private fun TarjetaAlerta(alerta: AlertaConduccion, modifier: Modifier = Modifier) {
    val fondo = if (alerta.grave) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contenido = if (alerta.grave) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = fondo,
        contentColor = contenido,
        shadowElevation = 6.dp,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                when {
                    alerta.llegada -> IconosApio.Hospital
                    alerta.grave -> IconosApio.Alerta
                    else -> IconosApio.Trafico
                },
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Text(alerta.texto, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChipCapa(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) },
        leadingIcon = if (seleccionado) {
            { Icon(IconosApio.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
        } else {
            null
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        elevation = FilterChipDefaults.filterChipElevation(elevation = 3.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BarraBusqueda(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 4.dp,
    ) {
        Row(
            Modifier.height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                IconosApio.Hospital,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "¿A qué hospital vamos?",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                IconosApio.Buscar,
                contentDescription = "Buscar hospital",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
