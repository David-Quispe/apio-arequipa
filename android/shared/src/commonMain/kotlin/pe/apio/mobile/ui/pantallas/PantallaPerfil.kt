package pe.apio.mobile.ui.pantallas

import androidx.compose.foundation.layout.statusBarsPadding
import kotlin.math.roundToInt
import pe.apio.mobile.ui.HaloPulsante
import pe.apio.mobile.ui.entradaSuave
import pe.apio.mobile.ui.numeroAnimado
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.modelo.Traslado
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.formatearKmCorto
import pe.apio.mobile.ui.minutosCortos
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes
import pe.apio.mobile.ui.theme.FondoNervaduras

/**
 * Pantalla "08 · Perfil" del rediseno. APIO no tiene backend de cuenta propio
 * para el rol Paramedico (entra directo, sin login), pero el rol Conductor si
 * inicia sesion real contra apio-microservicios: cuando [sesionConductor] no
 * es null se muestra su nombre y su ambulancia real (ver [DespachoViewModel]);
 * si es null (entro como Paramedico) se muestra una identidad generica, nunca
 * un nombre inventado. "Datos personales", "Credenciales" y "Contactos de
 * emergencia" quedan como filas marcadas "No disponible": APIO no tiene esos
 * datos en ningun backend todavia.
 */
@Composable
fun PantallaPerfil(
    historial: List<Traslado>,
    seguimientoActivo: Boolean,
    onToggleSeguimiento: () -> Unit,
    sesionConductor: SesionDespacho?,
    ambulancia: AmbulanciaDto?,
    onAbrirConfiguracion: () -> Unit = {},
    onCerrarSesion: () -> Unit = {},
    modifier: Modifier = Modifier,
    onCambiarRol: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    ) {
        Text("Perfil", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(20.dp))

        Box(Modifier.fillMaxWidth()) {
            FondoNervaduras(Modifier.fillMaxWidth().height(220.dp))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(136.dp), contentAlignment = Alignment.Center) {
                    // con el GPS prendido se nota que la unidad esta en servicio
                    if (seguimientoActivo) {
                        HaloPulsante(MaterialTheme.colorScheme.primary, Modifier.size(136.dp))
                    }
                    Box(
                        Modifier.size(96.dp).background(
                            MaterialTheme.colorScheme.primary,
                            ApioShapes.avatar,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val iniciales = sesionConductor?.nombre?.let { iniciales(it) }
                        if (iniciales != null) {
                            Text(
                                iniciales,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Icon(
                                IconosApio.Persona,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(44.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    sesionConductor?.nombre ?: "Personal autorizado",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InsigniaRol(if (sesionConductor != null) "Conductor" else "Paramédico")
                    if (ambulancia != null) {
                        InsigniaRol(ambulancia.placa)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (sesionConductor != null) {
                        ambulancia?.hospitalBaseNombre?.let { "Base en $it" } ?: "Sesión de conductor activa"
                    } else {
                        "Acceso local sin cuenta en el servidor"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (seguimientoActivo) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (seguimientoActivo) IconosApio.Check else IconosApio.MiUbicacion,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (seguimientoActivo) "En servicio · GPS activo" else "GPS real apagado",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        val promedioS = if (historial.isEmpty()) 0.0 else historial.map { it.tiempoSConTrafico }.average()
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaDato(
                IconosApio.Ruta,
                "${numeroAnimado(historial.size.toFloat()).roundToInt()}",
                "traslados",
                Modifier.weight(1f),
            )
            TarjetaDato(
                IconosApio.Historial,
                if (historial.isEmpty()) "–" else "${minutosCortos(promedioS)} min",
                "promedio",
                Modifier.weight(1f),
            )
            TarjetaDato(IconosApio.Navegacion, formatearKmCorto(historial.sumOf { it.distanciaM }), "recorridos", Modifier.weight(1f))
        }

        Spacer(Modifier.height(24.dp))
        Text("Cuenta", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth().entradaSuave(3),
        ) {
            Column {
                FilaAjuste(
                    IconosApio.MiUbicacion,
                    "Seguimiento GPS real",
                    "Servicio en primer plano con la ubicación del dispositivo",
                ) {
                    Switch(checked = seguimientoActivo, onCheckedChange = { onToggleSeguimiento() })
                }
                Divisor()
                FilaAjuste(IconosApio.Ia, "Recomendaciones con IA", "Google Gemini a través del backend de APIO") {}
                Divisor()
                FilaMenu(IconosApio.Persona, "Datos personales", disponible = false)
                Divisor()
                FilaMenu(IconosApio.Check, "Credenciales", disponible = false)
                Divisor()
                FilaMenu(IconosApio.Emergencia, "Contactos de emergencia", disponible = false)
                Divisor()
                FilaMenu(IconosApio.Hospital, "Configuración", disponible = true, onClick = onAbrirConfiguracion)
            }
        }

        if (sesionConductor != null) {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onCerrarSesion,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = ApioShapes.boton,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ApioColors.danger),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, ApioColors.danger.copy(alpha = 0.6f)),
            ) {
                Icon(IconosApio.Cerrar, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cerrar sesión")
            }
        } else {
            // El paramedico entra sin cuenta y la app lo recuerda: esta es la
            // forma de volver al login para entrar como conductor o central.
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onCambiarRol,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = ApioShapes.boton,
            ) {
                Text("Cambiar de rol")
            }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            "APIO · versión 1.0 · TECSUP 2026",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun iniciales(nombre: String): String =
    nombre.trim().split(" ").filter { it.isNotBlank() }.take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString("")

@Composable
private fun InsigniaRol(texto: String) {
    Surface(shape = ApioShapes.chip, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(
            texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun Divisor() {
    HorizontalDivider(Modifier.padding(start = 56.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun TarjetaDato(icono: ImageVector, valor: String, etiqueta: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.entradaSuave(1),
    ) {
        Column(Modifier.padding(14.dp)) {
            Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(8.dp))
            Text(valor, style = MaterialTheme.typography.titleMedium)
            Text(
                etiqueta,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FilaAjuste(
    icono: ImageVector,
    titulo: String,
    descripcion: String,
    accion: @Composable () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(titulo, style = MaterialTheme.typography.bodyLarge)
            Text(
                descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        accion()
    }
}

/** Fila de menu estilo Figma (icono + titulo + chevron). [disponible] = false
 * la deja atenuada y sin accion, con un rotulo "No disponible" en vez de la
 * flecha -- para no simular una funcion que todavia no existe. */
@Composable
private fun FilaMenu(
    icono: ImageVector,
    titulo: String,
    disponible: Boolean,
    onClick: () -> Unit = {},
) {
    val alfa = if (disponible) 1f else 0.5f
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (disponible) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alfa),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            titulo,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = alfa),
            modifier = Modifier.weight(1f),
        )
        if (disponible) {
            Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(
                "No disponible",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }
    }
}
