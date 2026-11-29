package pe.apio.mobile.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import pe.apio.mobile.shared.R

// Mismo proveedor y certificados que cualquier app con Google Fonts
// descargables (ver shared/src/androidMain/res/values/font_certs.xml,
// copia oficial de AndroidX). Si Play Services no esta disponible, Compose
// usa el fallback de sistema sin lanzar ninguna excepcion.
private val proveedor = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs,
)

private fun fuenteDescargable(nombre: String) = GoogleFont(nombre)

actual val FamiliaTitulos: FontFamily = FontFamily(
    Font(googleFont = fuenteDescargable("Bricolage Grotesque"), fontProvider = proveedor, weight = FontWeight.Bold),
    Font(
        googleFont = fuenteDescargable("Bricolage Grotesque"),
        fontProvider = proveedor,
        weight = FontWeight.ExtraBold,
    ),
    Font(
        googleFont = fuenteDescargable("Bricolage Grotesque"),
        fontProvider = proveedor,
        weight = FontWeight.SemiBold,
    ),
)

actual val FamiliaCuerpo: FontFamily = FontFamily(
    Font(googleFont = fuenteDescargable("Manrope"), fontProvider = proveedor, weight = FontWeight.Normal),
    Font(googleFont = fuenteDescargable("Manrope"), fontProvider = proveedor, weight = FontWeight.Medium),
    Font(googleFont = fuenteDescargable("Manrope"), fontProvider = proveedor, weight = FontWeight.SemiBold),
    Font(googleFont = fuenteDescargable("Manrope"), fontProvider = proveedor, weight = FontWeight.Bold),
    Font(googleFont = fuenteDescargable("Manrope"), fontProvider = proveedor, weight = FontWeight.ExtraBold),
)
