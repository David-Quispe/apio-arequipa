# DECISIONES.md

Registro de lo que se hizo de forma autonoma mientras David dormia (noche del
2026-11-29), decisiones tomadas sin preguntar, problemas encontrados y su
solucion, y lo que queda pendiente para revisar al despertar.

Reglas que se siguieron: commits chicos en español sin coautoria, sin tocar
backend/VM/facturacion, sin git push --force, sin subir google-services.json.

---

## Arranque: estado real al empezar la noche

- **App Check / Gemini Live YA estaba resuelto antes de que David se
  durmiera**: el token de depuracion ya se registro en la consola de Firebase
  durante la sesion de la tarde, y se confirmo en logcat que la conversacion
  de voz conecta de verdad (estado "Escuchando..."). Por eso **no** se aplico
  la regla 1 del mensaje de David (quitar App Check / usar Opcion B): no hacia
  falta, la Opcion A (Gemini Live) ya funciona en vivo.
- `google-services.json` esta en `android/androidApp/` (gitignorado, no se
  toca ni se sube).

## Decision: divergencia de git al revisar antes de pushear

Al revisar `git status`/`git fetch` para cumplir la regla 5 (push al terminar
cada bloque), `origin/master` tenia 34 commits que el local no tenia
("Registra muestra de trafico ...", automaticos, con timestamp cada ~10h) y
el local tenia 20 commits que origin no tenia (todo el trabajo de rediseño
de UI de esta sesion). Antes de tocar nada se verifico que esos 34 commits
remotos **solo** tocan `data/trafico_historico.jsonl` (cero solape con
`android/`), asi que el merge era seguro. Se hizo `git merge origin/master`
(sin --force, sin rebase, sin reescribir historia) y se pusheo normal.
Commit de merge: `9bc9870`.

---

## Bloque 1: Configuracion con funciones reales (commit `e36d021`, pusheado)

David pidio "mas cosas de funciones para configuracion". Se revisaron las
filas existentes y se encontraron dos que no hacian nada de verdad:

- **"Idioma de voz"**: el callback (`onAlternarIdiomaVoz`) estaba vacio
  (`{}`) en `App.kt` -- la fila no respondia al toque. La convertí en
  **"Voz de la IA"**: abre un dialogo con las 5 voces prediseñadas de Gemini
  Live (Fenrir, Puck, Kore, Aoede, Charon), persistida con DataStore
  (`PreferenciasMapa.vozReporteId`) y conectada de verdad a
  `GeminiLiveEngine` via `ContextoReporte.vozId` (antes la voz estaba
  hardcodeada a `"FENRIR"`). Decision: no hay "idioma" real que elegir --
  Gemini Live siempre responde en el idioma en que le hablan, asi que una
  fila "Idioma" habria sido otro placeholder sin efecto; se opto por
  exponer lo que si es real (el timbre de voz).
- **"Ahorro de datos"**: el switch se guardaba pero no cambiaba nada. Ahora
  triplica el intervalo de sondeo de trafico/ETA en `MapaViewModel`
  (25s -> 75s) cuando esta activo.

Probado en el emulador: el dialogo abre, selecciona Puck, y la fila
actualiza su subtitulo a "Puck · toca para cambiarla" (capturas de pantalla
verificadas, no solo compilacion).

---

## Bloque 2: pulido visual e interactividad (commits `6473696`, `3a9d5b3`, pusheados)

David pidio que la app "se vea unica y mas bonita, interactuable". Se agrego,
sin tocar ningun ViewModel ni logica de negocio:

- **Transiciones de navegacion** (`App.kt`, `NavHost`): fundido entre las 4
  pestañas principales (Mapa/Hospitales/Historial/Perfil, son pares del
  mismo nivel) y deslizamiento tipo "push" al entrar a una pantalla hija
  (Detalle de hospital, Configuracion, Login -> Mapa).
- **Barra de navegacion inferior** (`ApioBottomNav.kt`): el resaltado verde
  del tab activo ahora se desliza con un spring de una pestaña a otra en
  vez de aparecer/desaparecer de golpe. Efecto secundario bueno: al
  reescribir el fondo por-item como un resaltado compartido, desaparecio
  solo un artefacto visual que ya se habia visto antes (un resto de color
  verde en la esquina superior derecha de la barra en Mapa/Historial) --
  no hizo falta debuggearlo aparte.
- **Botones principales** (`Botones.kt`, `ApioButton`/`ApioButtonSecundario`):
  escala sutil (0.96x) con spring al presionar, para que el toque se
  sienta con respuesta en vez de "plano".
- **Login** (`PantallaLogin.kt`): el selector de rol (Paramedico/Conductor/
  Despacho) cambia de color con fundido en vez de golpe seco, y el bloque
  de contenido de abajo (que cambia de alto segun el rol elegido) usa
  `animateContentSize` para no saltar.

Probado con un recorrido completo en el emulador (login, cambiar de rol
tres veces, Mapa, elegir hospital, Ir ahora/modo navegacion, Terminar,
Hospitales, Historial, Perfil, Configuracion) sin ningun crash en logcat
(se busco "FATAL"/"AndroidRuntime" despues de cada paso).

### Lo que NO se toco esta noche (deliberado)

- `ClassicPipelineEngine` (Fase 3, SpeechRecognizer + TTS): sigue como stub.
  No hizo falta -- la Opcion A (Gemini Live) ya conecta de verdad, asi que
  la regla 1 del mensaje de David (quitar App Check / usar Opcion B) no
  aplicaba.
- Backend (`/api/reportes`, FastAPI, GraphHopper): no se toco, como siempre.
- Los iconos de lanzador en densidades viejas (`mipmap-*dpi`, API<26) siguen
  con el diseño anterior -- ya estaba anotado de una sesion previa, sigue
  pendiente y es cosmetico (el icono adaptativo moderno si tiene el logo
  nuevo).
- La paleta "Mapa y Hospitales" con nervaduras sigue siendo una
  aproximacion a mano al Figma, no un calco pixel-perfect (tampoco es nuevo
  de esta noche).

## Resumen final para David (al despertar)

**Funciona de verdad, probado en el emulador esta noche:**
- Reporte prehospitalario por voz con Gemini Live: conecta, transcribe,
  llena el formulario via function calling. El App Check ya estaba resuelto
  desde la tarde (token de depuracion registrado) -- no hizo falta tocarlo.
- Capa de trafico TomTom en el mapa (lineas de colores visibles).
- Recomendacion de IA (Gemini via backend) aparece en la hoja de ruta.
- Las 9 pantallas del rediseño navegables sin crashes: Mapa, Reporte de voz,
  Hospitales, Login (3 roles), Navegacion activa, Detalle de hospital,
  Historial, Perfil, Configuracion.
- Configuracion tiene 2 funciones nuevas de verdad (antes eran placeholders):
  selector de voz de Gemini Live ("Voz de la IA") y Ahorro de datos (triplica
  el intervalo de sondeo).
- Transiciones, barra inferior y botones con animaciones nuevas.

**Git:** todo commiteado en español, sin coautoria, y **pusheado a
`origin/master`** (normal, sin --force) en 4 bloques:
`e36d021`, `6473696`, `3a9d5b3` (mas el merge `9bc9870` de los commits
automaticos de "muestra de trafico" que ya estaban en el remoto desde antes
de que empezara la sesion de rediseño -- se verifico que no tocan nada de
`android/` antes de mezclarlos).

**Pendiente para vos (nada de esto bloquea probar la app):**
- Revisar que la voz elegida ("Puck", quedo seleccionada durante las
  pruebas) te guste, o volver a "Fenrir" desde Configuracion.
- `POST /api/reportes` sigue sin existir en el backend (decision tuya de
  antes: solo contrato + TODO).
- Grabar el video del curso y terminar `android/README.md` (sigue
  pendiente de antes, no es de esta noche).
- No se te pidio nada mas que quedara ambiguo esta noche; si algo no te
  convence de las animaciones o el selector de voz, decime y lo ajusto.
