package pe.apio.mobile

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.DataStorePreferenciasMapa
import pe.apio.mobile.datos.RoomRutaCacheStore
import pe.apio.mobile.datos.SelectorCuentaGoogle
import pe.apio.mobile.datos.SelectorCuentaGoogleAndroid
import pe.apio.mobile.datos.room.ApioDatabase
import pe.apio.mobile.mapa.ConfigMapa
import pe.apio.mobile.red.RetrofitApioApi
import pe.apio.mobile.red.RetrofitDespachoApi
import pe.apio.mobile.servicio.SeguimientoUbicacionServicio
import pe.apio.mobile.voz.GeminiLiveEngine
import pe.apio.mobile.widget.ClaveAbrirHospitalesWidget
import pe.apio.mobile.widget.ClaveDestinoWidget

// Backend desplegado en la VM de Azure (NGINX + HTTPS, dominio DuckDNS):
// funciona desde cualquier celular con datos o Wi-Fi.
private const val API_BASE_URL = "https://apio-arequipa.duckdns.org/api"

// Para desarrollo con el backend en tu PC y el emulador, usa esta otra
// (10.0.2.2 es el alias del emulador hacia el localhost del host):
// private const val API_BASE_URL = "http://10.0.2.2:8000/api"

// Gateway de apio-microservicios (modo conductor, pestana "Despacho"). Sale de
// GATEWAY_URL en local.properties (ver build.gradle.kts): sin esa linea apunta
// al emulador (10.0.2.2); en un celular real va la IP de la PC en el Wi-Fi.
private val GATEWAY_URL = BuildConfig.GATEWAY_URL

/**
 * Ademas de alojar el Composable [App], esta Activity es quien sabe de
 * Android "de verdad": arma la red con Retrofit, el cache con Room (ver datos/room),
 * y liga/desliga el foreground service de ubicacion real pidiendo el
 * permiso en tiempo de ejecucion. [App] en shared no conoce nada de esto --
 * solo recibe una fabrica de [ApioRepository] y un Flow de ubicacion.
 */
class MainActivity : ComponentActivity() {

    private var ubicacionActiva by mutableStateOf(false)
    private var servicioUbicacion by mutableStateOf<SeguimientoUbicacionServicio?>(null)
    private var ligadoAlServicio = false

    // Permiso de microfono para el reporte prehospitalario por voz (Fase 2).
    private var permisoMicrofono by mutableStateOf(false)
    private val pedirPermisoMicrofono = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { concedido -> permisoMicrofono = concedido }

    // Lo que pidio el widget "APIO Rapido" al abrir esta Activity (ver
    // pe.apio.mobile.widget.ApioQuickWidget): destino a repetir o la orden de
    // abrir el selector de hospitales para una ruta nueva. tokenPeticionWidget
    // sube en cada peticion (incluso repetida) para que App() la note aunque
    // el destino sea el mismo que la ultima vez.
    private var destinoWidget by mutableStateOf<String?>(null)
    private var abrirHospitalesWidget by mutableStateOf(false)
    private var tokenPeticionWidget by mutableStateOf(0L)

    // "Continuar con Google" del login: solo si local.properties trae
    // GOOGLE_WEB_CLIENT_ID (sin el, el boton no aparece).
    private val selectorCuentaGoogle: SelectorCuentaGoogle? by lazy {
        BuildConfig.GOOGLE_WEB_CLIENT_ID.takeIf { it.isNotBlank() }
            ?.let { SelectorCuentaGoogleAndroid(this, it) }
    }

    private val conexionServicio = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val local = binder as SeguimientoUbicacionServicio.EnlaceLocal
            servicioUbicacion = local.servicio()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            servicioUbicacion = null
        }
    }

    private val pedirPermisos = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { resultados ->
        if (resultados[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            iniciarSeguimientoReal()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val barraClara = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barraClara, navigationBarStyle = barraClara)
        super.onCreate(savedInstanceState)

        // Las claves de MapTiler y TomTom las conoce solo este modulo
        // (BuildConfig, leida de local.properties); el mapa vive en :shared
        // y las recibe por aqui.
        ConfigMapa.claveMapTiler = BuildConfig.MAPTILER_KEY
        ConfigMapa.claveTomTom = BuildConfig.TOMTOM_KEY

        inicializarAppCheckDeDesarrollo()
        permisoMicrofono = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        leerPeticionWidget(intent)

        setContent {
            App(
                crearRepositorio = {
                    // Retrofit para la red y Room para el cache local
                    val cache = RoomRutaCacheStore(applicationContext, ApioDatabase.obtener(applicationContext))
                    ApioRepository(RetrofitApioApi(API_BASE_URL), cache)
                },
                crearPreferenciasMapa = { DataStorePreferenciasMapa(applicationContext) },
                crearDespachoApi = { RetrofitDespachoApi(GATEWAY_URL) },
                crearMotorVoz = { GeminiLiveEngine() },
                crearSesionStore = { SesionEnArchivo(applicationContext) },
                selectorCuentaGoogle = selectorCuentaGoogle,
                permisoMicrofono = permisoMicrofono,
                onPedirPermisoMicrofono = { pedirPermisoMicrofono.launch(Manifest.permission.RECORD_AUDIO) },
                ubicacionReal = servicioUbicacion?.posicion,
                ubicacionActiva = ubicacionActiva,
                onToggleUbicacion = ::alternarSeguimientoReal,
                destinoInicial = destinoWidget,
                abrirSelectorHospitales = abrirHospitalesWidget,
                tokenPeticionWidget = tokenPeticionWidget,
            )
        }
    }

    /**
     * App Check es obligatorio para Firebase AI Logic (Gemini Live API,
     * Fase 2) desde jul-2026. El proveedor "debug" es solo para desarrollo:
     * imprime un token en Logcat la primera vez que hay que registrar a mano
     * en la consola de Firebase (Security > App Check > Apps > Manage debug
     * tokens). Sin google-services.json todavia (antes del setup de
     * Firebase) esto no rompe nada: Firebase.initialize sin configuracion
     * simplemente no hace nada util, y GeminiLiveEngine ya atrapa cualquier
     * fallo al conectar.
     */
    private fun inicializarAppCheckDeDesarrollo() {
        if (!BuildConfig.DEBUG) return
        try {
            Firebase.initialize(context = this)
            Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
        } catch (_: Exception) {
            // sin Firebase configurado todavia: la pantalla de reporte de voz
            // se queda en EstadoSesionVoz.Error en vez de romper la app
        }
    }

    // El widget abre esta Activity con singleTask (ver AndroidManifest.xml):
    // si ya estaba en memoria, llega aca en vez de pasar por onCreate.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        leerPeticionWidget(intent)
    }

    /** Lee los extras que puso el widget (ver ApioQuickWidget.accionNuevaRuta
     * y accionRepetirRuta) y los deja en estado para que App() reaccione. */
    private fun leerPeticionWidget(intent: Intent) {
        val destino = intent.getStringExtra(ClaveDestinoWidget.name)
        val abrirHospitales = intent.getBooleanExtra(ClaveAbrirHospitalesWidget.name, false)
        if (destino == null && !abrirHospitales) return
        destinoWidget = destino
        abrirHospitalesWidget = abrirHospitales
        tokenPeticionWidget++
    }

    private fun alternarSeguimientoReal() {
        if (ubicacionActiva) {
            detenerSeguimientoReal()
            return
        }
        val concedido = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (concedido) {
            iniciarSeguimientoReal()
        } else {
            pedirPermisos.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.POST_NOTIFICATIONS),
            )
        }
    }

    private fun iniciarSeguimientoReal() {
        val intent = Intent(this, SeguimientoUbicacionServicio::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        bindService(intent, conexionServicio, Context.BIND_AUTO_CREATE)
        ligadoAlServicio = true
        ubicacionActiva = true
    }

    private fun detenerSeguimientoReal() {
        if (ligadoAlServicio) {
            unbindService(conexionServicio)
            ligadoAlServicio = false
        }
        servicioUbicacion = null
        stopService(Intent(this, SeguimientoUbicacionServicio::class.java))
        ubicacionActiva = false
    }

    override fun onDestroy() {
        if (ligadoAlServicio) {
            unbindService(conexionServicio)
            ligadoAlServicio = false
        }
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
