package pe.apio.mobile.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Despacho", style = MaterialTheme.typography.headlineMedium)

        if (!disponible) {
            Text("El modo despacho no esta disponible en esta vista previa.")
            return@Column
        }

        if (estado.sesion == null) {
            FormularioLogin(cargando = estado.cargando, onIniciarSesion = onIniciarSesion)
        } else {
            PanelConductor(
                estado = estado,
                seguimientoActivo = seguimientoActivo,
                onToggleSeguimiento = onToggleSeguimiento,
                onCerrarSesion = onCerrarSesion,
                onActualizar = onActualizar,
                onAvanzar = onAvanzar,
            )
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

@Composable
private fun PanelConductor(
    estado: DespachoUiState,
    seguimientoActivo: Boolean,
    onToggleSeguimiento: () -> Unit,
    onCerrarSesion: () -> Unit,
    onActualizar: () -> Unit,
    onAvanzar: (String) -> Unit,
) {
    val ambulancia = estado.ambulancia
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Hola, ${estado.sesion?.nombre ?: ""}", style = MaterialTheme.typography.titleMedium)
            if (ambulancia != null) {
                Text("Ambulancia ${ambulancia.placa} (${ambulancia.tipo})")
                Text("Estado: ${ambulancia.estado}")
                ambulancia.hospitalBaseNombre?.let { Text("Base: $it") }
            }
            Text(
                if (seguimientoActivo) "GPS activo: tu ubicacion se envia al despacho cada 5 s"
                else "GPS apagado: el despacho no ve tu ubicacion",
            )
            Button(onClick = onToggleSeguimiento, modifier = Modifier.fillMaxWidth()) {
                Text(if (seguimientoActivo) "Detener GPS" else "Activar GPS")
            }
        }
    }

    val emergencia = estado.emergencia
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (emergencia == null) {
                Text("Sin emergencia asignada", style = MaterialTheme.typography.titleMedium)
                Text("Esperando que el despachador te asigne una. Se revisa solo cada 10 s.")
            } else {
                Text("Emergencia #${emergencia.id} (${emergencia.estado})", style = MaterialTheme.typography.titleMedium)
                emergencia.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it) }
                emergencia.etaMinutos?.let { Text("Llegada estimada: ${it.roundToInt()} min") }
                emergencia.distanciaMetros?.let { Text("Distancia: ${(it / 100).roundToInt() / 10.0} km") }
                Text("Ubicacion: ${emergencia.latitud}, ${emergencia.longitud}")
                if (emergencia.estado == "ASIGNADA") {
                    Button(
                        onClick = { onAvanzar("EN_RUTA") },
                        enabled = !estado.cargando,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Voy en camino") }
                }
                if (emergencia.estado == "EN_RUTA") {
                    Button(
                        onClick = { onAvanzar("ATENDIDA") },
                        enabled = !estado.cargando,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Marcar atendida") }
                }
            }
        }
    }

    OutlinedButton(onClick = onActualizar, modifier = Modifier.fillMaxWidth()) { Text("Actualizar ahora") }
    OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesion") }
}
