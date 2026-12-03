package pe.apio.mobile.ui.pantallas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.componentes.ApioButton
import pe.apio.mobile.ui.componentes.ApioButtonSecundario
import pe.apio.mobile.ui.componentes.CampoFormulario
import pe.apio.mobile.ui.componentes.EstadoCampo
import pe.apio.mobile.ui.componentes.OrbeDeVoz
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.ui.theme.ApioShapes
import pe.apio.mobile.viewmodel.ReporteVozUiState
import pe.apio.mobile.voz.CampoReporte
import pe.apio.mobile.voz.ContextoReporte
import pe.apio.mobile.voz.EstadoSesionVoz
import pe.apio.mobile.voz.Hablante
import pe.apio.mobile.voz.TurnoTranscripcion

/**
 * Pantalla de reporte prehospitalario por voz (Fase 2). El paramedico (no el
 * conductor) conversa con la IA mientras viaja: la IA pregunta, el formulario
 * se va llenando solo (ver [pe.apio.mobile.viewmodel.ReporteVozViewModel] y
 * [pe.apio.mobile.voz.VoiceReportEngine]). Cada campo tambien se puede tocar
 * y editar a mano.
 */
@Composable
fun PantallaReporteVoz(
    uiState: ReporteVozUiState,
    contexto: ContextoReporte,
    onPedirPermisoMicrofono: () -> Unit,
    onIniciar: (ContextoReporte) -> Unit,
    onEditarCampo: (CampoReporte, String) -> Unit,
    onCerrar: () -> Unit,
    modifier: Modifier = Modifier,
    onEnviar: () -> Unit = {},
    onPausar: () -> Unit = {},
) {
    val completados = CampoReporte.entries.count { uiState.reporte.valor(it).isNotBlank() }
    Column(modifier.fillMaxSize().background(ApioColors.forest)) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onCerrar) {
                Icon(IconosApio.Cerrar, contentDescription = "Cerrar reporte de voz", tint = ApioColors.texto)
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text("Reporte prehospitalario", style = MaterialTheme.typography.titleMedium, color = ApioColors.texto)
                Text(
                    "${contexto.hospitalDestino} · ETA ${contexto.etaMinutos} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = ApioColors.muted,
                )
            }
        }

        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            if (uiState.estadoSesion == EstadoSesionVoz.Escuchando || uiState.estadoSesion == EstadoSesionVoz.Conectando) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    OrbeDeVoz(escuchando = uiState.estadoSesion == EstadoSesionVoz.Escuchando, modifier = Modifier.height(180.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (uiState.estadoSesion == EstadoSesionVoz.Escuchando) "Escuchando…" else "Conectando…",
                    style = MaterialTheme.typography.titleMedium,
                    color = ApioColors.mint,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
            }

            EstadoSesionBarra(
                estado = uiState.estadoSesion,
                permisoMicrofono = uiState.permisoMicrofono,
                onPedirPermisoMicrofono = onPedirPermisoMicrofono,
                onIniciar = { onIniciar(contexto) },
            )

            if (uiState.envioPendiente || uiState.envioFallo || uiState.envioOk) {
                Spacer(Modifier.height(8.dp))
                AvisoEnvio(uiState.envioPendiente, uiState.envioFallo)
            }

            if (uiState.transcripcion.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Transcripción en vivo", style = MaterialTheme.typography.labelLarge, color = ApioColors.texto)
                Spacer(Modifier.height(6.dp))
                Transcripcion(uiState.transcripcion, Modifier.heightIn(max = 160.dp))
            }

            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween) {
                Text("Formulario", style = MaterialTheme.typography.labelLarge, color = ApioColors.texto)
                Text(
                    "$completados / ${CampoReporte.entries.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApioColors.apio,
                )
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { completados / CampoReporte.entries.size.toFloat() },
                modifier = Modifier.fillMaxWidth().height(4.dp),
                color = ApioColors.apio,
                trackColor = ApioColors.line,
            )
            Spacer(Modifier.height(10.dp))
            FormularioReporte(uiState, onEditarCampo, Modifier.weight(1f))
        }

        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            val enSesion = uiState.estadoSesion == EstadoSesionVoz.Escuchando ||
                uiState.estadoSesion == EstadoSesionVoz.Conectando
            ApioButtonSecundario(
                if (enSesion) "Pausar" else "Micrófono",
                onClick = { if (enSesion) onPausar() else onIniciar(contexto) },
                modifier = Modifier.weight(1f),
                icono = { Icon(IconosApio.Microfono, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
            ApioButton(
                // "Enviar al hospital" no entraba en una linea a media pantalla.
                if (uiState.envioPendiente) "Enviando…" else "Enviar",
                onClick = onEnviar,
                modifier = Modifier.weight(1f),
                habilitado = completados > 0 && !uiState.envioPendiente,
            )
        }
        Text(
            // Antes decia "El hospital recibe el reporte en tiempo real", que no
            // es cierto: se envia al tocar "Enviar" o cuando la IA lo finaliza.
            "Se guarda en este celular mientras lo llenas",
            style = MaterialTheme.typography.labelSmall,
            color = ApioColors.muted,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun EstadoSesionBarra(
    estado: EstadoSesionVoz,
    permisoMicrofono: Boolean,
    onPedirPermisoMicrofono: () -> Unit,
    onIniciar: () -> Unit,
) {
    if (!permisoMicrofono) {
        Surface(shape = ApioShapes.tarjetaMedia, color = ApioColors.surfaceHi) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(
                    "APIO necesita el micrófono para que el paramédico dicte el reporte.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ApioColors.texto,
                )
                Spacer(Modifier.height(10.dp))
                ApioButton("Dar permiso de micrófono", onClick = onPedirPermisoMicrofono)
            }
        }
        return
    }

    // Escuchando/Conectando ya se muestran con el orbe de voz arriba.
    when (estado) {
        EstadoSesionVoz.Inactiva -> {
            Surface(shape = ApioShapes.tarjetaMedia, color = ApioColors.surfaceHi) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Listo para empezar", style = MaterialTheme.typography.titleMedium, color = ApioColors.texto, modifier = Modifier.weight(1f))
                    ApioButton(
                        "Iniciar",
                        onClick = onIniciar,
                        icono = { Icon(IconosApio.Microfono, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
            }
        }
        is EstadoSesionVoz.Error -> {
            Surface(shape = ApioShapes.tarjetaMedia, color = ApioColors.danger.copy(alpha = 0.12f)) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("No se pudo conectar", style = MaterialTheme.typography.titleMedium, color = ApioColors.danger)
                    Text(estado.mensaje, style = MaterialTheme.typography.bodySmall, color = ApioColors.texto)
                    Spacer(Modifier.height(10.dp))
                    ApioButtonSecundario("Reintentar", onClick = onIniciar)
                }
            }
        }
        EstadoSesionVoz.Finalizada -> {
            Surface(shape = ApioShapes.tarjetaMedia, color = ApioColors.apio.copy(alpha = 0.12f)) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(IconosApio.Check, contentDescription = null, tint = ApioColors.apio)
                    Spacer(Modifier.width(12.dp))
                    Text("Reporte terminado", style = MaterialTheme.typography.titleMedium, color = ApioColors.texto)
                }
            }
        }
        else -> Unit
    }
}

@Composable
private fun AvisoEnvio(pendiente: Boolean, fallo: Boolean) {
    val texto = when {
        pendiente -> "Enviando reporte al hospital…"
        fallo -> "No se pudo enviar. El reporte quedó guardado en el celular; vuelve a tocar \"Enviar\" cuando tengas señal."
        else -> "Reporte enviado al hospital."
    }
    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (pendiente) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(texto, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Transcripcion(turnos: List<TurnoTranscripcion>, modifier: Modifier = Modifier) {
    val estadoLista = rememberLazyListState()
    LaunchedEffect(turnos.size) {
        if (turnos.isNotEmpty()) estadoLista.animateScrollToItem(turnos.size - 1)
    }
    LazyColumn(modifier.fillMaxWidth(), state = estadoLista, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(turnos) { turno -> TurnoBurbuja(turno) }
    }
}

@Composable
private fun TurnoBurbuja(turno: TurnoTranscripcion) {
    val esParamedico = turno.hablante == Hablante.PARAMEDICO
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (esParamedico) Arrangement.End else Arrangement.Start) {
        Surface(
            shape = if (esParamedico) ApioShapes.burbujaUsuario else ApioShapes.burbujaIa,
            color = if (esParamedico) ApioColors.apio.copy(alpha = 0.14f) else ApioColors.surfaceHi,
        ) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(
                    if (esParamedico) "Paramédico" else "APIO IA",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (esParamedico) ApioColors.apio else ApioColors.mint,
                )
                Text(turno.texto, style = MaterialTheme.typography.bodyMedium, color = ApioColors.texto)
            }
        }
    }
}

@Composable
private fun FormularioReporte(
    uiState: ReporteVozUiState,
    onEditarCampo: (CampoReporte, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estadoLista = rememberLazyListState()
    LazyColumn(modifier.fillMaxWidth(), state = estadoLista, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items(CampoReporte.entries) { campo ->
            val valor = uiState.reporte.valor(campo)
            val estadoCampo = when {
                campo in uiState.reporte.camposPendientes -> EstadoCampo.PENDIENTE
                valor.isNotBlank() -> EstadoCampo.COMPLETADO
                else -> EstadoCampo.VACIO
            }
            CampoFormulario(
                etiqueta = campo.etiqueta,
                valor = valor,
                estado = estadoCampo,
                onValorCambia = { onEditarCampo(campo, it) },
            )
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
