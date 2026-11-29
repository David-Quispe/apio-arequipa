package pe.apio.mobile.ui.theme

import androidx.compose.ui.text.font.FontFamily

/**
 * Bricolage Grotesque (titulos, ETA, cifras, botones principales) y Manrope
 * (cuerpo, etiquetas, chips), cargadas como Google Fonts descargables en
 * Android (ver Fuentes.android.kt). Si la descarga falla (sin red la
 * primera vez, Play Services viejo) Compose cae solo al tipografia por
 * defecto: nunca rompe la pantalla.
 */
expect val FamiliaTitulos: FontFamily
expect val FamiliaCuerpo: FontFamily
