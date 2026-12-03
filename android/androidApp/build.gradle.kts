import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Clave de MapTiler (teselas vectoriales del mapa). Vive en local.properties,
// que esta en .gitignore: nunca se sube al repositorio. Si falta, la app usa
// un estilo libre sin clave (ver ConfigMapa en :shared).
val propiedadesLocales = Properties().apply {
    val archivo = rootDir.resolve("local.properties")
    if (archivo.exists()) archivo.inputStream().use { load(it) }
}
val claveMapTiler: String = propiedadesLocales.getProperty("MAPTILER_KEY", "").trim()

// Clave de TomTom (Traffic Flow Tiles), tambien en local.properties. Sin ella
// el boton de trafico del mapa queda sin efecto (ver ConfigMapa en :shared).
val claveTomTom: String = propiedadesLocales.getProperty("TOMTOM_KEY", "").trim()

// Direccion del api-gateway de apio-microservicios (pestana "Despacho"). Por
// defecto sirve para el emulador; para un celular real poner en
// local.properties GATEWAY_URL=http://<IP de tu PC en el Wi-Fi>:8080
val urlGateway: String = propiedadesLocales.getProperty("GATEWAY_URL", "").trim()
    .ifEmpty { "http://10.0.2.2:8080" }

// OAuth client ID de tipo "Web" (Google Cloud) para "Continuar con Google" en
// el login de conductor/despacho. Es el mismo GOOGLE_CLIENT_ID del auth-service.
// Vacio = el boton de Google no aparece.
val clienteWebGoogle: String = propiedadesLocales.getProperty("GOOGLE_WEB_CLIENT_ID", "").trim()

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.googleServices) apply false
}

// El plugin de Google Services exige google-services.json (Fase 2: Gemini
// Live API via Firebase AI Logic). Sin ese archivo el plugin rompe el build
// para cualquiera que todavia no hizo el setup de Firebase, asi que se aplica
// solo si existe (ver android/README o el mensaje del asistente con los
// pasos de consola). Sin Firebase configurado, la pantalla de reporte de voz
// simplemente muestra "no se pudo conectar", igual que las demas claves.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    // Red: Retrofit + OkHttp (los modelos @Serializable vienen de :shared)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinxSerialization)

    // Persistencia local: Room (cache de hospitales, ultima ruta e historial)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    // Widget de pantalla de inicio (Jetpack Glance) + worker periodico de trafico.
    // glance-material3 declara material3 en scope "runtime" en su pom (lo
    // resuelve en tiempo de ejecucion, no de compilacion): hay que pedirlo
    // aca explicitamente para poder usar GlanceTheme/ColorProviders. Es el
    // mismo artefacto que :shared (org.jetbrains.compose.material3), asi
    // que Gradle lo resuelve a una sola version (sin clases duplicadas).
    implementation(libs.compose.material3)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(libs.androidx.work.runtimeKtx)

    // Preferencia persistida (on/off de la capa de trafico en el mapa)
    implementation(libs.androidx.datastore.preferences)

    // Login con las cuentas de Google del telefono (Credential Manager)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.playServicesAuth)
    implementation(libs.googleid)

    // Firebase AI Logic (Gemini Live API para el reporte de voz, Fase 2).
    // App Check es obligatorio desde jul-2026; el proveedor "debug" es solo
    // para desarrollo, nunca debe ir en un build de produccion.
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.ai)
    debugImplementation(libs.firebase.appcheck.debug)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "pe.apio.mobile"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "pe.apio.mobile"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        buildConfigField("String", "MAPTILER_KEY", "\"$claveMapTiler\"")
        buildConfigField("String", "TOMTOM_KEY", "\"$claveTomTom\"")
        buildConfigField("String", "GATEWAY_URL", "\"$urlGateway\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$clienteWebGoogle\"")
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}