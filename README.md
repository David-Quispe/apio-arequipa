<div align="center">

# 🚑 APIO

**App Android para ambulancias en Arequipa**

Ruta más rápida al hospital usando los privilegios de vía de una ambulancia y el tráfico en tiempo real,
navegación giro por giro y reporte prehospitalario por voz.

![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-minSdk%2024-3DDC84?logo=android&logoColor=white)
![MVVM](https://img.shields.io/badge/Arquitectura-MVVM-0B6E99)
![Room](https://img.shields.io/badge/Room-2.8-3DDC84)
![Retrofit](https://img.shields.io/badge/Retrofit-3-48B983)
![MapLibre](https://img.shields.io/badge/MapLibre-13.6-396CB2)
![Gemini](https://img.shields.io/badge/IA-Gemini-8E75B2?logo=googlegemini&logoColor=white)

TECSUP · Diseño y Desarrollo de Software · IV ciclo · 2026 — Proyecto individual de David Quispe

**Video de demostración (3–5 min):** _pendiente de enlace_

</div>

---

## 📌 El problema

Google Maps y Waze calculan rutas para autos particulares. Una ambulancia en emergencia **puede** ir en
contraflujo, usar el carril exclusivo o cruzar en rojo, pero ningún navegador lo tiene en cuenta. Además,
mientras viajan, el paramédico tiene las manos ocupadas y no puede llenar el reporte del paciente.

**APIO** resuelve las dos cosas desde el celular del equipo de la ambulancia.

## ✨ Funcionalidades

| | Funcionalidad | Qué hace |
|---|---|---|
| 🗺️ | **Ruta al hospital** | Ruta real con ETA con y sin tráfico (TomTom), avenidas congestionadas y privilegios de vía disponibles en cada una ("Carril exclusivo Av. Ejército · 6.6") |
| ⚠️ | **Riesgo de demora** | Bajo / medio / alto, calculado en el mismo celular con el tráfico y los privilegios de la ruta |
| ✨ | **Recomendación IA** | Consejo corto para el conductor generado por Gemini con los datos reales de la ruta |
| 🧭 | **Modo navegación** | Cámara 3D que sigue a la ambulancia, indicaciones de giro con flecha, distancia y aviso hablado |
| 🔁 | **Viaje que no se pierde** | Si la app se cierra a mitad del traslado, al abrirla retoma la ruta donde iba |
| 🎙️ | **Reporte por voz** | Un asistente de voz (Gemini Live) pregunta los datos del paciente y llena el formulario solo |
| 🏥 | **Hospitales** | Establecimientos de salud de Arequipa (RENIPRESS + OpenStreetMap) con búsqueda, filtro y detalle |
| 🕓 | **Historial** | Traslados realizados, guardados en el celular |
| 🚨 | **Despacho** | Conductor y central reciben emergencias y reportan la ubicación de la ambulancia |
| 📶 | **Sin señal** | Hospitales, última ruta, historial y borrador del reporte quedan guardados en Room |
| 📱 | **Widget** | Tráfico de las avenidas principales en la pantalla de inicio (Jetpack Glance) |
| 🌙 | **Tema oscuro** | Toda la app y el mapa cambian a oscuro |

## 👥 Roles y navegación

```mermaid
flowchart LR
    Inicio([Abrir APIO]) --> Rol{¿Quién es?}

    Rol -->|Paramédico<br/>sin login| Mapa
    Rol -->|Conductor<br/>login JWT| Despacho
    Rol -->|Central<br/>login JWT| Central

    subgraph Pestañas
        Mapa[🗺️ Mapa]
        Hospitales[🏥 Hospitales]
        Historial[🕓 Historial]
        Perfil[👤 Perfil]
    end

    Mapa --> Navegacion[🧭 Modo navegación]
    Mapa --> Voz[🎙️ Reporte por voz]
    Hospitales --> Detalle[Detalle del hospital]
    Despacho --> Mapa
    Perfil -->|Cambiar de rol| Rol
```

## 🚑 Un traslado de principio a fin

```mermaid
sequenceDiagram
    actor P as Paramédico
    participant App as App APIO
    participant API as Servidor de rutas
    participant G as Gemini

    P->>App: Elige el hospital
    App->>API: Pide la ruta desde la ubicación actual
    API-->>App: Ruta + ETA con tráfico + privilegios de vía
    App->>App: Calcula el riesgo de demora
    App->>API: Pide la recomendación
    API->>G: Datos reales de la ruta
    G-->>API: Recomendación
    API-->>App: "Usa el carril exclusivo de Av. Ejército…"
    P->>App: Iniciar ruta (GPS real)
    loop Cada lectura del GPS
        App->>App: Próximo giro + aviso hablado
    end
    P->>App: Reporte por voz durante el viaje
    App->>App: Llega al hospital → traslado al historial
```

## 🎙️ Reporte prehospitalario por voz

El asistente pregunta un dato a la vez y, por cada respuesta, llama a una función de la app que guarda ese
campo. El formulario se va llenando en pantalla mientras se habla.

```mermaid
sequenceDiagram
    actor P as Paramédico
    participant L as Gemini Live
    participant App as App APIO
    participant DB as Room

    L->>P: "¿Cuál es el motivo de la emergencia?"
    P->>L: "Se cortó todo un dedo con una amoladora"
    L->>App: actualizar_campo(motivo_emergencia, "corte de un dedo…")
    App->>DB: Guarda el borrador
    App-->>L: ok · faltan: nivel_consciencia, frecuencia_cardiaca…
    L->>P: "Entendido. ¿Nivel de consciencia?"
    Note over L,App: Solo se puede finalizar cuando no falta ningún campo
```

Campos: edad, sexo, motivo, nivel de consciencia (AVPU), frecuencia cardíaca, presión arterial, SpO2,
frecuencia respiratoria, temperatura, alergias, medicación, antecedentes, intervenciones y hora de inicio.
El hospital de destino y el ETA se copian solos de la ruta activa.

## 🏗️ Arquitectura (MVVM)

```mermaid
flowchart TB
    subgraph Vista["🎨 Vista · Jetpack Compose"]
        Pantallas["Pantallas y componentes<br/>Material 3"]
    end

    subgraph VM["🧠 ViewModel · StateFlow"]
        MapaVM[MapaViewModel]
        HospVM[HospitalesViewModel]
        HistVM[HistorialViewModel]
        VozVM[ReporteVozViewModel]
        DespVM["DespachoViewModel<br/>CentralViewModel"]
    end

    subgraph Modelo["📦 Modelo · Datos"]
        Repo[ApioRepository]
        Retrofit["Retrofit<br/>(red)"]
        Room["Room<br/>(cache local)"]
        DataStore["DataStore<br/>(preferencias)"]
    end

    subgraph Android["📱 Servicios de Android"]
        GPS["Foreground service<br/>de ubicación"]
        Motor["Motor de voz<br/>Gemini Live"]
        Widget["Widget + WorkManager"]
    end

    Pantallas -- eventos --> VM
    VM -- uiState --> Pantallas
    MapaVM & HospVM & HistVM & DespVM --> Repo
    VozVM --> Motor
    Repo --> Retrofit
    Repo --> Room
    MapaVM --> DataStore
    GPS -- posición --> MapaVM
```

- La **Vista** solo lee `uiState` y le avisa al ViewModel lo que hizo el usuario.
- Los **ViewModels** guardan el estado de cada pantalla en un `StateFlow` y sobreviven a las rotaciones.
- El **repositorio** decide de dónde salen los datos: del servidor o, si no hay red, de Room. Depende de
  interfaces (`ApioApi`, `RutaCacheStore`), por eso los tests usan versiones falsas sin red ni base de datos.

| ViewModel | Responsabilidad |
|---|---|
| `MapaViewModel` | Ruta, tráfico, riesgo, IA, GPS, navegación, viaje retomado y llegada |
| `HospitalesViewModel` | Lista de hospitales, con reintento automático si no vino del servidor |
| `HistorialViewModel` | Traslados guardados en Room |
| `ReporteVozViewModel` | Sesión de voz y borrador del reporte prehospitalario |
| `DespachoViewModel` | Emergencias asignadas al conductor y ubicación de su ambulancia |
| `CentralViewModel` | Creación y seguimiento de emergencias desde la central |

## 🧰 Tecnologías

| Capa | Tecnología |
|---|---|
| Lenguaje y UI | Kotlin 2.4 · Compose Multiplatform 1.11 · Material 3 |
| Arquitectura | MVVM · `StateFlow` · Navigation Compose |
| Red | Retrofit 3 · OkHttp · kotlinx.serialization |
| Datos locales | Room 2.8 (KSP) · DataStore |
| Mapa | MapLibre Native 13.6 · estilos de MapTiler |
| IA | Gemini (recomendación) · Gemini Live con Firebase AI Logic (voz) · heurística propia de riesgo |
| Android | Foreground service de ubicación · texto a voz · Jetpack Glance · WorkManager |
| Tests | kotlin.test · kotlinx-coroutines-test |
| SDK | minSdk 24 · targetSdk 36 · AGP 9 |

## 📂 Estructura del proyecto

```
android/
├── shared/src/
│   ├── commonMain/kotlin/pe/apio/mobile/
│   │   ├── modelo/        datos de la app (ruta, hospital, traslado, emergencia)
│   │   ├── red/           contratos de red (ApioApi, DespachoApi)
│   │   ├── datos/         ApioRepository, preferencias y sesión
│   │   ├── viewmodel/     los 6 ViewModels
│   │   ├── ui/            pantallas, componentes y tema (ApioTheme)
│   │   ├── mapa/          rumbo, progreso sobre la ruta e indicaciones de giro
│   │   ├── ia/            EstimadorRiesgo (riesgo de demora)
│   │   ├── voz/           reporte prehospitalario y motor de voz
│   │   └── navegacion/    rutas entre pantallas
│   ├── androidMain/       mapa con MapLibre y texto a voz
│   └── commonTest/        tests
└── androidApp/src/main/kotlin/pe/apio/mobile/
    ├── MainActivity.kt    arma el repositorio, permisos y servicio
    ├── red/               Retrofit
    ├── datos/room/        base de datos Room
    ├── servicio/          SeguimientoUbicacionServicio (GPS)
    ├── voz/               GeminiLiveEngine
    └── widget/            widget de tráfico
```

El resto del repositorio son los servidores que usa la app (`backend/`, `routing/`, `infra/`) y la versión
web del sistema (`frontend/`).

## 🌐 Servicios que usa la app

```mermaid
flowchart LR
    App["📱 App APIO"]

    App -- "Retrofit · HTTPS" --> Rutas["Servidor de rutas<br/>FastAPI"]
    App -- "Retrofit · JWT" --> Gateway["apio-microservicios<br/>despacho"]
    App -- "Firebase AI Logic" --> Live["Gemini Live<br/>reporte por voz"]

    Rutas --> GH["GraphHopper<br/>mapa vial de Arequipa"]
    Rutas --> PG[("PostgreSQL + PostGIS<br/>privilegios de vía")]
    Rutas --> TT["TomTom<br/>tráfico en vivo"]
    Rutas --> Gem["Gemini<br/>recomendación"]
```

La clave de Gemini para las recomendaciones vive solo en el servidor, nunca dentro del APK.

## ▶️ Cómo ejecutarla

La app ya apunta al servidor desplegado, así que basta un celular o emulador con internet.

```bash
cd android
./gradlew :androidApp:installDebug
```

O abrir `android/` en **Android Studio** y ejecutar `androidApp`.

Claves opcionales en `android/local.properties` (no se sube al repositorio):

```properties
# Estilos del mapa (sin ella usa un estilo libre de OpenFreeMap)
MAPTILER_KEY=tu_clave
# Sistema de despacho (sin ella usa http://10.0.2.2:8080, el de tu PC desde el emulador)
GATEWAY_URL=https://tu-gateway
# Boton "Continuar con Google" (sin ella el boton no aparece)
GOOGLE_WEB_CLIENT_ID=tu_client_id.apps.googleusercontent.com
```

El reporte por voz necesita además un proyecto de Firebase (`google-services.json`) con App Check.

## 🧪 Tests

```bash
cd android
./gradlew :shared:testAndroidHostTest
```

| Qué se prueba | Ejemplos |
|---|---|
| Repositorio y cache | Si el servidor falla, los datos salen de Room; si Room falla, la ruta igual se muestra |
| ViewModels | Un solo traslado por viaje, viaje retomado al reabrir, paramédico recordado, despacho |
| Navegación | Rumbo, progreso sobre la ruta, giros a la izquierda/derecha, distancias redondeadas |
| IA | Clasificación del riesgo de demora |
| Reporte por voz | Nombres de campo que manda la IA aunque vengan en español o con tildes |

## 📍 Área de cobertura

- **Origen:** toda la zona urbana de Arequipa Metropolitana.
- **Privilegios de vía verificados en campo:** Av. Ejército, Puente Grau, Av. Bolognesi, Av. Dolores,
  Av. Daniel Alcides Carrión y Av. Goyeneche / Peral / El Filtro.
- **Tráfico en vivo:** 16 avenidas principales.

---

<div align="center">

Detalle técnico de la app y mapeo contra la rúbrica del curso: [android/README.md](android/README.md)

</div>
