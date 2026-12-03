package pe.apio.mobile.ui.pantallas

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pe.apio.mobile.ui.componentes.ApioButton
import pe.apio.mobile.ui.componentes.ApioButtonSecundario
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioLogo
import pe.apio.mobile.ui.theme.ApioShapes
import pe.apio.mobile.ui.theme.FondoNervaduras
import pe.apio.mobile.ui.theme.PaisajeApio

/** Rol elegido en el selector segmentado del login (spec 04). */
enum class RolLogin { PARAMEDICO, CONDUCTOR, DESPACHO }

/**
 * Pantalla "04 · Inicio de sesión" del rediseño. APIO no tiene un backend de
 * autenticación propio para paramédicos: ese rol entra directo al mapa (es
 * una puerta de acceso local, no una cuenta real). Los roles Conductor y
 * Despacho inician sesión de verdad contra apio-microservicios (ver
 * DespachoViewModel y CentralViewModel).
 */
@Composable
fun PantallaLogin(
    cargando: Boolean,
    mensajeError: String?,
    onIngresarParamedico: () -> Unit,
    onIngresarConductor: (correo: String, clave: String) -> Unit,
    onIngresarDespacho: (correo: String, clave: String) -> Unit,
    modifier: Modifier = Modifier,
    // null = sin login con Google (falta GOOGLE_WEB_CLIENT_ID o es un preview)
    onGoogleConductor: (() -> Unit)? = null,
    onGoogleDespacho: (() -> Unit)? = null,
) {
    var rol by rememberSaveable { mutableStateOf(RolLogin.PARAMEDICO) }
    var verAyudaClave by rememberSaveable { mutableStateOf(false) }
    var correo by rememberSaveable { mutableStateOf("") }
    var clave by rememberSaveable { mutableStateOf("") }

    Box(modifier.fillMaxSize().background(ApioColors.forest)) {
        FondoNervaduras(Modifier.fillMaxSize())
        PaisajeApio(Modifier.fillMaxWidth().height(150.dp).align(Alignment.BottomCenter))
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(top = 32.dp, bottom = 166.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(ApioLogo, contentDescription = null, tint = androidx.compose.ui.graphics.Color.Unspecified, modifier = Modifier.size(72.dp))
            Spacer(Modifier.height(12.dp))
            Text(
                "APIO",
                style = MaterialTheme.typography.displaySmall,
                color = ApioColors.apio,
                letterSpacing = 6.sp,
            )
            Text(
                "Rutas rápidas para ambulancias",
                style = MaterialTheme.typography.bodyMedium,
                color = ApioColors.muted,
            )

            Spacer(Modifier.height(32.dp))
            SelectorRol(rol, onCambiar = { rol = it })
            Spacer(Modifier.height(20.dp))

            Column(Modifier.fillMaxWidth().animateContentSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (rol == RolLogin.PARAMEDICO) {
                    Text(
                        "Como paramédico entras directo al mapa: no hace falta cuenta, el reporte " +
                            "y la ruta se guardan en este celular.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApioColors.muted,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    ApioButton("Ingresar", onClick = onIngresarParamedico, modifier = Modifier.fillMaxWidth())
                } else if (rol == RolLogin.CONDUCTOR) {
                    CamposCredenciales(correo, { correo = it }, clave, { clave = it })
                    Spacer(Modifier.height(16.dp))
                    ApioButton(
                        if (cargando) "Entrando…" else "Ingresar",
                        onClick = { onIngresarConductor(correo, clave) },
                        habilitado = !cargando && correo.isNotBlank() && clave.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        icono = if (cargando) {
                            { CircularProgressIndicator(Modifier.size(18.dp), color = ApioColors.forest, strokeWidth = 2.dp) }
                        } else {
                            null
                        },
                    )
                    BotonGoogle(onGoogleConductor, cargando)
                } else {
                    CamposCredenciales(correo, { correo = it }, clave, { clave = it })
                    Spacer(Modifier.height(16.dp))
                    ApioButton(
                        if (cargando) "Entrando…" else "Ingresar a la central",
                        onClick = { onIngresarDespacho(correo, clave) },
                        habilitado = !cargando && correo.isNotBlank() && clave.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    BotonGoogle(onGoogleDespacho, cargando)
                }
            }

            // El error viene del conductor/central: en Paramedico no aplica.
            if (mensajeError != null && rol != RolLogin.PARAMEDICO) {
                Spacer(Modifier.height(12.dp))
                Text(mensajeError, style = MaterialTheme.typography.bodySmall, color = ApioColors.danger, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.weight(1f))
            // El paramedico no tiene contrasena: el enlace solo va en Conductor/Despacho.
            if (rol != RolLogin.PARAMEDICO) {
                TextButton(onClick = { verAyudaClave = true }) {
                    Text(
                        "¿Olvidaste tu contraseña?",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApioColors.mint,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "Acceso exclusivo para personal autorizado",
                style = MaterialTheme.typography.labelSmall,
                color = ApioColors.muted,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (verAyudaClave) DialogoAyudaClave(onCerrar = { verAyudaClave = false })
}

@Composable
private fun SelectorRol(rol: RolLogin, onCambiar: (RolLogin) -> Unit) {
    Surface(shape = ApioShapes.tarjetaMedia, color = ApioColors.surface) {
        Row(Modifier.padding(4.dp)) {
            RolLogin.entries.forEach { opcion ->
                val activo = opcion == rol
                val fondo by androidx.compose.animation.animateColorAsState(
                    if (activo) ApioColors.apio else androidx.compose.ui.graphics.Color.Transparent,
                    label = "fondoRol",
                )
                val texto by androidx.compose.animation.animateColorAsState(
                    if (activo) ApioColors.forest else ApioColors.muted,
                    label = "textoRol",
                )
                Surface(
                    onClick = { onCambiar(opcion) },
                    shape = RoundedCornerShape(16.dp),
                    color = fondo,
                ) {
                    Text(
                        when (opcion) {
                            RolLogin.PARAMEDICO -> "Paramédico"
                            RolLogin.CONDUCTOR -> "Conductor"
                            RolLogin.DESPACHO -> "Despacho"
                        },
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = texto,
                    )
                }
            }
        }
    }
}

@Composable
private fun CamposCredenciales(
    correo: String,
    onCorreo: (String) -> Unit,
    clave: String,
    onClave: (String) -> Unit,
) {
    var verClave by rememberSaveable { mutableStateOf(false) }
    val colores = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ApioColors.apio,
        unfocusedBorderColor = ApioColors.line,
        focusedTextColor = ApioColors.texto,
        unfocusedTextColor = ApioColors.texto,
        cursorColor = ApioColors.apio,
        focusedLabelColor = ApioColors.apio,
        unfocusedLabelColor = ApioColors.muted,
    )
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = correo,
            onValueChange = onCorreo,
            label = { Text("Correo") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = ApioShapes.tarjetaMedia,
            colors = colores,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = clave,
            onValueChange = onClave,
            label = { Text("Contraseña") },
            singleLine = true,
            visualTransformation = if (verClave) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { verClave = !verClave }) {
                    Text(if (verClave) "Ocultar" else "Ver", color = ApioColors.apio)
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = ApioShapes.tarjetaMedia,
            colors = colores,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** "Continuar con Google": abre el selector de cuentas del telefono. No se
 * muestra si [onClick] es null (login con Google no configurado). */
@Composable
private fun BotonGoogle(onClick: (() -> Unit)?, cargando: Boolean) {
    if (onClick == null) return
    Spacer(Modifier.height(12.dp))
    ApioButtonSecundario(
        "Continuar con Google",
        onClick = onClick,
        habilitado = !cargando,
        modifier = Modifier.fillMaxWidth(),
        icono = {
            Text("G", fontWeight = FontWeight.Bold, color = ApioColors.mint)
            Spacer(Modifier.size(10.dp))
        },
    )
}

/** APIO no manda correos de recuperacion: la clave la restablece la central. */
@Composable
private fun DialogoAyudaClave(onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        confirmButton = { TextButton(onClick = onCerrar) { Text("Entendido") } },
        title = { Text("¿Olvidaste tu contraseña?") },
        text = {
            Text(
                "Pide a la central que restablezca tu clave, o entra con " +
                    "\"Continuar con Google\" si tu correo de Google es el mismo " +
                    "que tienes registrado en APIO.",
            )
        },
    )
}
