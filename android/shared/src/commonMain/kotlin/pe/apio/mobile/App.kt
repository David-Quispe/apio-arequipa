package pe.apio.mobile

import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import pe.apio.mobile.datos.ResultadoCuentaGoogle
import pe.apio.mobile.datos.SelectorCuentaGoogle
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.PreferenciasMapa
import pe.apio.mobile.datos.PreferenciasMapaEnMemoria
import pe.apio.mobile.modelo.PosicionGps
import pe.apio.mobile.navegacion.Rutas
import pe.apio.mobile.red.ApioApiClient
import pe.apio.mobile.red.DespachoApi
import pe.apio.mobile.ui.EstadoPantalla
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.componentes.ApioBottomNav
import pe.apio.mobile.ui.componentes.ItemNav
import pe.apio.mobile.ui.pantallas.PantallaBienvenida
import pe.apio.mobile.ui.pantallas.PantallaCentral
import pe.apio.mobile.ui.pantallas.PantallaConfiguracion
import pe.apio.mobile.ui.pantallas.PantallaDespacho
import pe.apio.mobile.ui.pantallas.PantallaDetalleHospital
import pe.apio.mobile.ui.pantallas.PantallaHistorial
import pe.apio.mobile.ui.pantallas.PantallaHospitales
import pe.apio.mobile.ui.pantallas.PantallaLogin
import pe.apio.mobile.ui.pantallas.PantallaMapa
import pe.apio.mobile.ui.pantallas.PantallaPerfil
import pe.apio.mobile.ui.pantallas.PantallaReporteVoz
import pe.apio.mobile.ui.pantallas.RolLogin
import pe.apio.mobile.ui.theme.ApioTheme
import pe.apio.mobile.viewmodel.CentralViewModel
import pe.apio.mobile.viewmodel.DespachoViewModel
import pe.apio.mobile.datos.SesionStore
import pe.apio.mobile.viewmodel.HistorialViewModel
import pe.apio.mobile.viewmodel.HospitalesViewModel
import pe.apio.mobile.viewmodel.MapaViewModel
import pe.apio.mobile.viewmodel.RepositorioHolder
import pe.apio.mobile.viewmodel.ReporteVozViewModel
import pe.apio.mobile.voz.ContextoReporte
import pe.apio.mobile.voz.VoiceReportEngine
import pe.apio.mobile.voz.VoiceReportEngineNulo

// Cuanto se ve la pantalla de bienvenida antes de desvanecerse.
private const val DURACION_BIENVENIDA_MS = 2_300L

// Backend desplegado en la VM de Azure (NGINX + HTTPS de Let's Encrypt,
// dominio DuckDNS): funciona desde cualquier celular con datos o Wi-Fi.
private const val API_BASE_URL = "https://apio-arequipa.duckdns.org/api"

// Para desarrollo con el backend en tu PC y el emulador, cambia la de arriba
// por esta (10.0.2.2 es el alias del emulador hacia el localhost del host;
// ver network_security_config.xml para el permiso de trafico sin cifrar):
// private const val API_BASE_URL = "http://10.0.2.2:8000/api"

private val itemsNavPrincipal = listOf(
    ItemNav("Mapa", IconosApio.Mapa, Rutas.MAPA),
    ItemNav("Hospitales", IconosApio.Hospital, Rutas.HOSPITALES),
    ItemNav("Historial", IconosApio.Historial, Rutas.HISTORIAL),
    ItemNav("Perfil", IconosApio.Persona, Rutas.PERFIL),
)

/**
 * La V del MVVM: dibuja el estado de [MapaViewModel], [HospitalesViewModel]
 * e [HistorialViewModel] y les avisa lo que hace el usuario. Los ViewModels
 * viven mientras la Activity, asi que navegar entre pantallas no recalcula
 * nada. La navegación usa Navigation Compose (ver [pe.apio.mobile.navegacion.Rutas]);
 * ningún ViewModel cambió de lógica por el rediseño, solo la capa de vista.
 *
 * [crearRepositorio] lo inyecta MainActivity (con Retrofit y Room ya
 * conectados); por defecto crea uno sin cache, solo para el @Preview.
 * [ubicacionReal] es la ubicacion GPS que entrega SeguimientoUbicacionServicio
 * cuando esta prendido el seguimiento real; null mientras esta apagado.
 */
@Composable
@Preview
fun App(
    crearRepositorio: () -> ApioRepository = { ApioRepository(ApioApiClient(API_BASE_URL)) },
    crearPreferenciasMapa: () -> PreferenciasMapa = { PreferenciasMapaEnMemoria() },
    ubicacionReal: StateFlow<PosicionGps?>? = null,
    ubicacionActiva: Boolean = false,
    onToggleUbicacion: () -> Unit = {},
    // Lo que pidio el widget "APIO Rapido" (ver androidApp/.../widget):
    // repetir una ruta por nombre de hospital, o abrir el selector para una
    // nueva. tokenPeticionWidget sube en cada peticion del widget (incluso
    // con el mismo destino) para que el LaunchedEffect de abajo la note.
    destinoInicial: String? = null,
    abrirSelectorHospitales: Boolean = false,
    tokenPeticionWidget: Long = 0L,
    // Backend de microservicios (modos conductor y despacho): null = no disponible (preview).
    crearDespachoApi: () -> DespachoApi? = { null },
    // Motor del reporte de voz (Fase 2): GeminiLiveEngine en la app real,
    // nulo en el @Preview (:shared no depende de Firebase, Android-only).
    crearMotorVoz: () -> VoiceReportEngine = { VoiceReportEngineNulo() },
    crearSesionStore: () -> SesionStore? = { null },
    // Selector de cuentas de Google del telefono (Credential Manager, en
    // androidApp). null = sin boton "Continuar con Google".
    selectorCuentaGoogle: SelectorCuentaGoogle? = null,
    permisoMicrofono: Boolean = false,
    onPedirPermisoMicrofono: () -> Unit = {},
) {
    // Un repositorio compartido y un ViewModel por responsabilidad (MVVM):
    // Mapa (ruta, trafico, IA, GPS), Hospitales (lista) e Historial (Room).
    val repositorio = viewModel { RepositorioHolder(crearRepositorio()) }.repositorio
    val viewModel = viewModel { MapaViewModel(repositorio, crearPreferenciasMapa()) }
    val hospitalesViewModel = viewModel { HospitalesViewModel(repositorio) }
    val historialViewModel = viewModel { HistorialViewModel(repositorio) }
    val despachoViewModel = viewModel { DespachoViewModel(crearDespachoApi(), repositorio, crearSesionStore()) }
    val centralViewModel = viewModel { CentralViewModel(crearDespachoApi(), crearSesionStore()) }
    val centralState by centralViewModel.uiState.collectAsStateWithLifecycle()
    val reporteVozViewModel = viewModel { ReporteVozViewModel(repositorio, crearMotorVoz()) }
    val despachoState by despachoViewModel.uiState.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hospitalesState by hospitalesViewModel.uiState.collectAsStateWithLifecycle()
    val historialState by historialViewModel.uiState.collectAsStateWithLifecycle()
    val reporteVozState by reporteVozViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(permisoMicrofono) { reporteVozViewModel.permisoMicrofonoCambio(permisoMicrofono) }

    // Reporte de voz: pantalla completa por encima de todo (no es una ruta
    // del NavHost: es el mismo overlay sin importar en qué pestaña está el
    // usuario), solo con ruta activa (de ahí saca el hospital destino y el
    // ETA, sin preguntarlos). Se esconde sola si la ruta deja de existir o
    // si Configuración apagó el reporte por voz.
    var mostrarReporteVoz by rememberSaveable { mutableStateOf(false) }
    val contextoReporteVoz = (uiState.estado as? EstadoPantalla.Exito)?.let { exito ->
        ContextoReporte(
            hospitalDestino = exito.ruta.destino.nombre,
            etaMinutos = kotlin.math.round(exito.ruta.tiempoSConTrafico / 60).toInt().coerceAtLeast(1),
            vozId = uiState.vozReporteId,
        )
    }

    // La bienvenida se muestra una sola vez por apertura de la app
    var bienvenidaVista by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!bienvenidaVista) {
            delay(DURACION_BIENVENIDA_MS)
            bienvenidaVista = true
        }
    }

    val navController = rememberNavController()
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    // al entrar a Historial o Perfil se leen los ultimos traslados de Room
    LaunchedEffect(rutaActual) {
        if (rutaActual == Rutas.HISTORIAL || rutaActual == Rutas.PERFIL) historialViewModel.recargar()
    }

    // Peticion del widget "APIO Rapido": "Nueva ruta" abre el selector, y
    // "Repetir ultima" o un acceso directo de la lista queda pendiente hasta
    // que la lista de hospitales termine de cargar (puede no estar lista
    // todavia si la app se acaba de abrir desde el widget).
    var destinoPendienteWidget by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(tokenPeticionWidget) {
        if (tokenPeticionWidget == 0L) return@LaunchedEffect
        if (abrirSelectorHospitales) navController.navegarATab(Rutas.HOSPITALES)
        destinoPendienteWidget = destinoInicial
    }
    LaunchedEffect(destinoPendienteWidget, hospitalesState.hospitales) {
        val destino = destinoPendienteWidget ?: return@LaunchedEffect
        val hospital = hospitalesState.hospitales.find { it.nombre == destino } ?: return@LaunchedEffect
        viewModel.seleccionarHospital(hospital)
        navController.navegarATab(Rutas.MAPA)
        destinoPendienteWidget = null
    }

    LaunchedEffect(ubicacionActiva, despachoState.sesion) {
        despachoViewModel.seguimiento(ubicacionActiva && despachoState.sesion != null)
    }

    if (ubicacionReal != null) {
        LaunchedEffect(ubicacionReal) {
            ubicacionReal.collect { posicion ->
                if (posicion != null) {
                    viewModel.actualizarUbicacionReal(posicion.punto, posicion.rumbo, posicion.velocidadMs)
                    // modo conductor: manda la posicion al despacho (si inicio sesion)
                    despachoViewModel.reportarUbicacion(posicion.punto.lat, posicion.punto.lon, posicion.rumbo ?: 0f)
                }
            }
        }
    }

    // Traslado a medias (Android cerro la app durante el viaje): se vuelve
    // directo al mapa con la ruta y el GPS real, sin pasar por el login.
    LaunchedEffect(uiState.trasladoRetomado, rutaActual) {
        if (!uiState.trasladoRetomado || rutaActual == null) return@LaunchedEffect
        if (rutaActual == Rutas.LOGIN) {
            navController.navigate(Rutas.MAPA) { popUpTo(Rutas.LOGIN) { inclusive = true } }
        }
        if (!ubicacionActiva) onToggleUbicacion()
        viewModel.confirmarTrasladoRetomado()
    }

    // El paramedico no tiene cuenta: si ya entro antes, la app abre directo
    // en el mapa (sale de ahi con "Cambiar de rol" en Perfil).
    LaunchedEffect(uiState.paramedicoRecordado, rutaActual) {
        if (uiState.paramedicoRecordado && rutaActual == Rutas.LOGIN &&
            despachoState.sesion == null && centralState.sesion == null
        ) {
            navController.navigate(Rutas.MAPA) { popUpTo(Rutas.LOGIN) { inclusive = true } }
        }
    }

    // Al iniciar sesion desde el login se pasa a la pantalla del rol; si la
    // sesion se cierra (token vencido, etc.) estando ahi, se vuelve al login.
    LaunchedEffect(despachoState.sesion, centralState.sesion, rutaActual) {
        val destino = when {
            rutaActual == Rutas.LOGIN && despachoState.sesion != null -> Rutas.DESPACHO
            rutaActual == Rutas.LOGIN && centralState.sesion != null -> Rutas.CENTRAL
            rutaActual == Rutas.DESPACHO && despachoState.sesion == null -> Rutas.LOGIN
            rutaActual == Rutas.CENTRAL && centralState.sesion == null -> Rutas.LOGIN
            else -> return@LaunchedEffect
        }
        navController.navigate(destino) { popUpTo(0) }
    }

    ApioTheme {
        Box(Modifier.fillMaxSize()) {
            Scaffold(
                // Sin insets automaticos: el mapa va de borde a borde (debajo de
                // la barra de estado) y cada pantalla maneja su propio margen.
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                containerColor = MaterialTheme.colorScheme.background,
            ) { relleno ->
                val contenido = Modifier.fillMaxSize().padding(bottom = relleno.calculateBottomPadding())
                val conFondo = contenido.background(MaterialTheme.colorScheme.background)

                NavHost(
                    navController = navController,
                    startDestination = Rutas.LOGIN,
                    modifier = Modifier.fillMaxSize(),
                    // Entre las 4 pestañas principales se funde (son pares, no
                    // hay una jerarquía izquierda/derecha); al entrar a una
                    // pantalla hija (Detalle, Configuración, Login->Mapa) se
                    // desliza como una navegación normal.
                    enterTransition = {
                        if (esCambioDeTab(this)) fadeIn(tween(200))
                        else {
                            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) +
                                fadeIn(tween(300))
                        }
                    },
                    exitTransition = {
                        if (esCambioDeTab(this)) fadeOut(tween(150))
                        else {
                            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) +
                                fadeOut(tween(150))
                        }
                    },
                    popEnterTransition = {
                        if (esCambioDeTab(this)) fadeIn(tween(200))
                        else {
                            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) +
                                fadeIn(tween(300))
                        }
                    },
                    popExitTransition = {
                        if (esCambioDeTab(this)) fadeOut(tween(150))
                        else {
                            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) +
                                fadeOut(tween(150))
                        }
                    },
                ) {
                    composable(Rutas.LOGIN) {
                        val scopeLogin = rememberCoroutineScope()
                        // Abre la hoja de cuentas y pasa el ID token al ViewModel
                        // del rol; cancelar no muestra error.
                        fun conGoogle(
                            selector: SelectorCuentaGoogle,
                            alElegir: (String) -> Unit,
                            alFallar: (String) -> Unit,
                        ) {
                            scopeLogin.launch {
                                when (val resultado = selector.elegir()) {
                                    is ResultadoCuentaGoogle.Elegida -> alElegir(resultado.idToken)
                                    is ResultadoCuentaGoogle.Fallo -> alFallar(resultado.mensaje)
                                    ResultadoCuentaGoogle.Cancelado -> Unit
                                }
                            }
                        }
                        PantallaLogin(
                            cargando = despachoState.cargando || centralState.cargando,
                            mensajeError = despachoState.mensaje ?: centralState.mensaje,
                            onIngresarParamedico = {
                                viewModel.recordarParamedico(true)
                                navController.navigate(Rutas.MAPA) { popUpTo(Rutas.LOGIN) { inclusive = true } }
                            },
                            // cada intento limpia el error que haya dejado el otro rol
                            onIngresarConductor = { correo, clave ->
                                centralViewModel.cerrarSesion()
                                despachoViewModel.iniciarSesion(correo, clave)
                            },
                            onIngresarDespacho = { correo, clave ->
                                despachoViewModel.cerrarSesion()
                                centralViewModel.iniciarSesion(correo, clave)
                            },
                            onGoogleConductor = selectorCuentaGoogle?.let { selector ->
                                {
                                    centralViewModel.cerrarSesion()
                                    conGoogle(selector, despachoViewModel::iniciarSesionGoogle, despachoViewModel::mostrarError)
                                }
                            },
                            onGoogleDespacho = selectorCuentaGoogle?.let { selector ->
                                {
                                    despachoViewModel.cerrarSesion()
                                    conGoogle(selector, centralViewModel::iniciarSesionGoogle, centralViewModel::mostrarError)
                                }
                            },
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.MAPA) {
                        PantallaMapa(
                            uiState = uiState,
                            hospitales = hospitalesState.hospitales,
                            seguimientoActivo = ubicacionActiva,
                            onToggleSeguimiento = onToggleUbicacion,
                            onTapMapa = viewModel::moverOrigen,
                            onTapHospital = viewModel::seleccionarHospital,
                            onCerrarRuta = viewModel::cerrarPanel,
                            onReintentar = { hospital ->
                                // si la lista de hospitales no vino del servidor, se pide de nuevo
                                hospitalesViewModel.recargarSiHaceFalta()
                                viewModel.seleccionarHospital(hospital)
                            },
                            onBuscar = { navController.navegarATab(Rutas.HOSPITALES) },
                            modifier = contenido,
                            // el mapa es solo modo oscuro en el rediseno
                            temaOscuro = false,
                            onLlegadaVista = viewModel::confirmarLlegada,
                            onToggleTrafico = viewModel::alternarTrafico,
                            onAbrirReporteVoz = { if (uiState.reporteVozActivo) mostrarReporteVoz = true },
                        )
                    }
                    composable(Rutas.HOSPITALES) {
                        PantallaHospitales(
                            hospitales = hospitalesState.hospitales,
                            origen = uiState.origen,
                            estado = uiState.estado,
                            onElegir = { hospital ->
                                navController.navigate(Rutas.detalleHospital(hospital.clave()))
                            },
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.HISTORIAL) {
                        PantallaHistorial(
                            historial = historialState.traslados,
                            onNuevaEmergencia = { navController.navegarATab(Rutas.HOSPITALES) },
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.PERFIL) {
                        PantallaPerfil(
                            historial = historialState.traslados,
                            seguimientoActivo = ubicacionActiva,
                            onToggleSeguimiento = onToggleUbicacion,
                            sesionConductor = despachoState.sesion,
                            ambulancia = despachoState.ambulancia,
                            onAbrirConfiguracion = { navController.navigate(Rutas.CONFIGURACION) },
                            onCerrarSesion = {
                                despachoViewModel.cerrarSesion()
                                navController.navigate(Rutas.LOGIN) { popUpTo(0) }
                            },
                            onCambiarRol = {
                                viewModel.recordarParamedico(false)
                                navController.navigate(Rutas.LOGIN) { popUpTo(0) }
                            },
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.CONFIGURACION) {
                        PantallaConfiguracion(
                            uiState = uiState,
                            onVolver = { navController.popBackStack() },
                            onAlternarTrafico = viewModel::alternarTrafico,
                            onAlternarMapa3D = viewModel::alternarMapa3D,
                            onAlternarCentros = viewModel::alternarTodosLosCentros,
                            onAlternarReporteVoz = viewModel::alternarReporteVoz,
                            onAlternarVozAsistente = viewModel::alternarVozAsistente,
                            onElegirVozReporte = viewModel::elegirVozReporte,
                            onAlternarAvisoContraflujo = viewModel::alternarAvisoContraflujo,
                            onAlternarAvisoCruceRojo = viewModel::alternarAvisoCruceRojo,
                            onAlternarSirena = viewModel::alternarSirenaSincronizada,
                            onAlternarAhorroDatos = viewModel::alternarAhorroDatos,
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.DESPACHO) {
                        PantallaDespacho(
                            estado = despachoState,
                            disponible = despachoViewModel.disponible,
                            seguimientoActivo = ubicacionActiva,
                            onToggleSeguimiento = onToggleUbicacion,
                            onIniciarSesion = despachoViewModel::iniciarSesion,
                            onCerrarSesion = { despachoViewModel.cerrarSesion() },
                            onActualizar = despachoViewModel::refrescar,
                            onAvanzar = despachoViewModel::avanzar,
                            onRecogerPaciente = despachoViewModel::recogerPaciente,
                            modifier = conFondo,
                        )
                    }
                    composable(Rutas.CENTRAL) {
                        PantallaCentral(
                            estado = centralState,
                            onCrear = centralViewModel::crearEmergencia,
                            onCancelar = centralViewModel::cancelarEmergencia,
                            onActualizar = centralViewModel::refrescar,
                            onCerrarSesion = { centralViewModel.cerrarSesion() },
                            modifier = conFondo,
                        )
                    }
                    composable(
                        Rutas.DETALLE_HOSPITAL,
                        arguments = listOf(navArgument("codigo") { type = NavType.StringType }),
                    ) { entrada ->
                        val codigo = entrada.arguments?.getString("codigo")
                        val hospital = hospitalesState.hospitales.find { it.clave() == codigo }
                        if (hospital == null) {
                            LaunchedEffect(Unit) { navController.popBackStack() }
                        } else {
                            LaunchedEffect(hospital.nombre) { viewModel.seleccionarHospital(hospital) }
                            val camposListos = reporteVozState.reporte.valores.size
                            PantallaDetalleHospital(
                                hospital = hospital,
                                origen = uiState.origen,
                                estado = uiState.estado,
                                camposReporteListos = camposListos,
                                totalCamposReporte = pe.apio.mobile.voz.CampoReporte.entries.size,
                                onVolver = { navController.popBackStack() },
                                onIrAhora = {
                                    if (!ubicacionActiva) onToggleUbicacion()
                                    navController.navigate(Rutas.MAPA) {
                                        popUpTo(Rutas.MAPA) { inclusive = true }
                                    }
                                },
                                onReportePrevio = {
                                    if (uiState.reporteVozActivo) mostrarReporteVoz = true
                                },
                                modifier = conFondo,
                            )
                        }
                    }
                }

                // Barra flotante solo en las 4 pestañas principales, y nunca en
                // modo conducción (ruta activa + GPS real): ahí la hoja de ruta
                // compacta ya ocupa esa franja de abajo (ver 05 Navegación activa).
                val enModoNavegacion = uiState.estado is EstadoPantalla.Exito && ubicacionActiva
                if (rutaActual in Rutas.tabsPrincipales && !enModoNavegacion) {
                    ApioBottomNav(
                        items = itemsNavPrincipal,
                        rutaActual = rutaActual,
                        onSeleccionar = { item -> navController.navegarATab(item.ruta) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-14).dp),
                    )
                }
            }

            // Bienvenida: tapa la app mientras carga el mapa y se desvanece sola
            AnimatedVisibility(
                visible = !bienvenidaVista,
                enter = EnterTransition.None,
                exit = fadeOut(tween(500)) + scaleOut(tween(500), targetScale = 1.08f),
            ) {
                PantallaBienvenida()
            }

            // Reporte prehospitalario por voz (Fase 2): pantalla completa por
            // encima de todo, como un dialogo.
            if (mostrarReporteVoz && contextoReporteVoz != null) {
                PantallaReporteVoz(
                    uiState = reporteVozState,
                    contexto = contextoReporteVoz,
                    onPedirPermisoMicrofono = onPedirPermisoMicrofono,
                    onIniciar = reporteVozViewModel::iniciarSesion,
                    onEditarCampo = reporteVozViewModel::editarCampo,
                    onEnviar = reporteVozViewModel::enviar,
                    onPausar = reporteVozViewModel::pausar,
                    onCerrar = {
                        reporteVozViewModel.salir()
                        mostrarReporteVoz = false
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                )
            }
            // Si la ruta se cierra mientras se esta reportando, no tiene
            // sentido seguir mostrando el formulario con un contexto viejo.
            LaunchedEffect(contextoReporteVoz) {
                if (contextoReporteVoz == null && mostrarReporteVoz) {
                    reporteVozViewModel.salir()
                    mostrarReporteVoz = false
                }
            }
        }
    }
}

/** Cambia de pestaña principal sin apilar historial (como una barra inferior
 * de verdad): si ya estaba en esa pestaña no hace nada. Mapa es el ancla del
 * grupo de pestañas (primer tab), así que nunca se saca del back stack. */
private fun androidx.navigation.NavHostController.navegarATab(ruta: String) {
    if (currentDestination?.route == ruta) return
    navigate(ruta) {
        popUpTo(Rutas.MAPA) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** true si la transición es entre dos de las 4 pestañas principales (Mapa,
 * Hospitales, Historial, Perfil): esas se funden entre sí; el resto (abrir
 * un detalle, Configuración, el login inicial) se desliza como push normal. */
private fun esCambioDeTab(scope: AnimatedContentTransitionScope<NavBackStackEntry>): Boolean {
    val desde = scope.initialState.destination.route
    val hacia = scope.targetState.destination.route
    return desde in Rutas.tabsPrincipales && hacia in Rutas.tabsPrincipales
}

/** Clave estable para un hospital en la ruta de navegación: el código
 * IPRESS si existe, o un hash determinístico de nombre+posición si solo
 * viene de OpenStreetMap (sin espacios ni símbolos: segura para una ruta). */
private fun pe.apio.mobile.modelo.Hospital.clave(): String =
    codigo ?: "osm${(nombre + posicion.lat + posicion.lon).hashCode()}"
