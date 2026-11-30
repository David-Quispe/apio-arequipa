package pe.apio.mobile.ui.pantallas

import pe.apio.mobile.ui.componentes.BannerApio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import pe.apio.mobile.mapa.MapaApio
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import pe.apio.mobile.viewmodel.DespachoUiState

/**
 * Modo conductor: inicio de sesion en el gateway de apio-microservicios y, ya
 * dentro, el estado de la ambulancia, el GPS y la emergencia asignada.
 */
@Composable
fun PantallaDespacho(
    estado: DespachoUiState,
    disponible: Boolean,
    seguimientoActivo: Boolean,
    onToggleSeguimiento: () -> Unit,
    onIniciarSesion: (String, String) -> Unit,
    onCerrarSesion: () -> Unit,
    onActualizar: () -> Unit,
    onAvanzar: (String) -> Unit,
    onRecogerPaciente: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Con la sesion iniciada el conductor siempre ve el mapa
    if (estado.sesion != null && estado.ambulancia != null) {
        VistaMapa(
            estado = estado,
            seguimientoActivo = seguimientoActivo,
            onToggleSeguimiento = onToggleSeguimiento,
            onAvanzar = onAvanzar,
            onRecogerPaciente = onRecogerPaciente,
            onCerrarSesion = onCerrarSesion,
            modifier = modifier,
        )
        return
    }

    Column(
        modifier = modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BannerApio(
            titulo = estado.ambulancia?.hospitalBaseNombre ?: "Despacho",
            detalle = estado.sesion?.let { "Hola, ${it.nombre}" } ?: "Modo conductor",
        )

        if (!disponible) {
            Text("El modo despacho no esta disponible en esta vista previa.")
            return@Column
        }

        if (estado.sesion == null) {
            FormularioLogin(cargando = estado.cargando, onIniciarSesion = onIniciarSesion)
        } else {
            Text("Cargando tu ambulancia...")
            OutlinedButton(onClick = onActualizar, modifier = Modifier.fillMaxWidth()) { Text("Reintentar") }
            OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesion") }
        }

        estado.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun FormularioLogin(cargando: Boolean, onIniciarSesion: (String, String) -> Unit) {
    var correo by rememberSaveable { mutableStateOf("conductor@apio.pe") }
    var clave by rememberSaveable { mutableStateOf("") }

    Text("Inicia sesion como conductor para recibir emergencias.")
    OutlinedTextField(
        value = correo,
        onValueChange = { correo = it },
        label = { Text("Correo") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = clave,
        onValueChange = { clave = it },
        label = { Text("Contrasena") },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        modifier = Modifier.fillMaxWidth(),
    )
    Button(
        onClick = { onIniciarSesion(correo, clave) },
        enabled = !cargando && correo.isNotBlank() && clave.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(if (cargando) "Entrando..." else "Iniciar sesion")
    }
}

/** Mapa a pantalla completa. Sin emergencia muestra la ambulancia; con una,
 * la ruta al paciente (o al hospital base) y los botones para avanzarla. */
@Composable
private fun VistaMapa(
    estado: DespachoUiState,
    seguimientoActivo: Boolean,
    onToggleSeguimiento: () -> Unit,
    onAvanzar: (String) -> Unit,
    onRecogerPaciente: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val emergencia = estado.emergencia
    val ambulancia = estado.ambulancia ?: return
    val camino = estado.camino
    val origen = estado.posicion ?: LatLon(ambulancia.latitud, ambulancia.longitud)
    val enRuta = emergencia?.estado == "EN_RUTA"
    var siguiendo by remember { mutableStateOf(true) }
    val destino = estado.destino
    val nombreDestino = if (estado.pacienteABordo) {
        estado.hospitalBase?.nombre ?: "Hospital base"
    } else {
        "Paciente"
    }
    val marcador = destino?.let { listOf(Hospital(nombre = nombreDestino, tipo = "Otro", posicion = it)) }.orEmpty()

    Column(modifier = modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            MapaApio(
                modifier = Modifier.fillMaxSize(),
                origen = origen,
                rumbo = estado.rumbo,
                hospitales = marcador,
                rutaPuntos = camino?.puntos.orEmpty(),
                modoNavegacion = enRuta && seguimientoActivo && estado.posicion != null && camino != null,
                siguiendoCamara = siguiendo,
                onCamaraMovidaPorUsuario = { siguiendo = false },
            )
            if (!siguiendo) {
                Button(
                    onClick = { siguiendo = true },
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                ) { Text("Centrar") }
            }
        }
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (emergencia == null) {
                Text("Sin emergencia asignada", style = MaterialTheme.typography.titleMedium)
                Text("${ambulancia.placa} · ${ambulancia.estado}")
                ambulancia.hospitalBaseNombre?.let { Text("Base: $it") }
                Text(
                    if (seguimientoActivo) "GPS activo: el despacho ve tu ubicacion"
                    else "GPS apagado: el despacho no ve tu ubicacion",
                )
                Button(onClick = onToggleSeguimiento, modifier = Modifier.fillMaxWidth()) {
                    Text(if (seguimientoActivo) "Detener GPS" else "Activar GPS")
                }
                OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) {
                    Text("Cerrar sesion")
                }
            } else {
                Text(
                    if (estado.pacienteABordo) "Hacia $nombreDestino" else "Emergencia #${emergencia.id}: ir al paciente",
                    style = MaterialTheme.typography.titleMedium,
                )
                emergencia.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it) }
                when {
                    camino != null -> Text(
                        "${(camino.tiempoS / 60).roundToInt().coerceAtLeast(1)} min · " +
                            "${(camino.distanciaM / 100).roundToInt() / 10.0} km",
                    )
                    estado.errorRuta != null -> Text(estado.errorRuta, color = MaterialTheme.colorScheme.error)
                    else -> Text("Calculando ruta...")
                }
                if (!seguimientoActivo) {
                    OutlinedButton(onClick = onToggleSeguimiento, modifier = Modifier.fillMaxWidth()) {
                        Text("Activar GPS")
                    }
                }
                if (!enRuta) {
                    Button(
                        onClick = {
                            if (!seguimientoActivo) onToggleSeguimiento()
                            siguiendo = true
                            onAvanzar("EN_RUTA")
                        },
                        enabled = !estado.cargando,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Voy en camino") }
                } else {
                    if (!estado.pacienteABordo && ambulancia.hospitalBaseNombre != null) {
                        Button(
                            onClick = {
                                siguiendo = true
                                onRecogerPaciente()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Paciente a bordo: ir al hospital") }
                    }
                    OutlinedButton(
                        onClick = { onAvanzar("ATENDIDA") },
                        enabled = !estado.cargando,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Marcar atendida") }
                }
            }
            estado.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}
