package pe.apio.mobile.ui.pantallas

import pe.apio.mobile.ui.componentes.BannerApio
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.viewmodel.CentralUiState

private data class LugarEmergencia(val nombre: String, val latitud: Double, val longitud: Double)

// Puntos de referencia aproximados de Arequipa para registrar sin escribir coordenadas.
private val LUGARES = listOf(
    LugarEmergencia("Plaza de Armas", -16.3988, -71.5369),
    LugarEmergencia("Yanahuara", -16.3878, -71.5417),
    LugarEmergencia("Cayma", -16.3897, -71.5463),
    LugarEmergencia("Cerro Colorado", -16.3775, -71.5603),
    LugarEmergencia("Paucarpata", -16.4281, -71.5034),
)

private val ESTADOS_ABIERTOS = setOf("REGISTRADA", "ASIGNADA", "EN_RUTA")

/**
 * Modo despacho (central): registra una emergencia, muestra las que siguen
 * abiertas y el estado de las ambulancias. El backend elige la ambulancia.
 */
@Composable
fun PantallaCentral(
    estado: CentralUiState,
    onCrear: (latitud: Double, longitud: Double, descripcion: String) -> Unit,
    onCancelar: (Long) -> Unit,
    onActualizar: () -> Unit,
    onCerrarSesion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // un despachador solo recibe las ambulancias de su centro; el admin, las de todos
        val centro = estado.ambulancias.mapNotNull { it.hospitalBaseNombre }.distinct().singleOrNull()
        BannerApio(
            titulo = centro ?: "Central de despacho",
            detalle = estado.sesion?.let { "Hola, ${it.nombre}" } ?: "",
        )

        FormularioEmergencia(estado.ambulancias, estado.cargando, onCrear)
        estado.aviso?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        estado.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        val abiertas = estado.emergencias.filter { it.estado in ESTADOS_ABIERTOS }
        Text("Emergencias abiertas (${abiertas.size})", style = MaterialTheme.typography.titleLarge)
        if (abiertas.isEmpty()) Text("No hay emergencias abiertas.")
        abiertas.forEach { TarjetaEmergencia(it, estado.ambulancias, estado.cargando, onCancelar) }

        Text("Ambulancias", style = MaterialTheme.typography.titleLarge)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (estado.ambulancias.isEmpty()) Text("Cargando ambulancias...")
                estado.ambulancias.forEach { Text("${it.placa}: ${it.estado.replace('_', ' ')}") }
            }
        }

        OutlinedButton(onClick = onActualizar, modifier = Modifier.fillMaxWidth()) { Text("Actualizar ahora") }
        OutlinedButton(onClick = onCerrarSesion, modifier = Modifier.fillMaxWidth()) { Text("Cerrar sesion") }
    }
}

@Composable
private fun FormularioEmergencia(
    ambulancias: List<AmbulanciaDto>,
    cargando: Boolean,
    onCrear: (Double, Double, String) -> Unit,
) {
    var descripcion by rememberSaveable { mutableStateOf("") }
    var lugar by rememberSaveable { mutableStateOf("") }

    // ademas de los puntos fijos, "junto a" cada ambulancia libre (util para pruebas)
    val opciones = LUGARES + ambulancias.filter { it.estado == "DISPONIBLE" }
        .map { LugarEmergencia("Junto a ${it.placa}", it.latitud, it.longitud) }
    val elegido = opciones.find { it.nombre == lugar }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nueva emergencia", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Que ocurrio") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Donde (desliza para ver mas)")
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                opciones.forEach { opcion ->
                    FilterChip(
                        selected = opcion.nombre == lugar,
                        onClick = { lugar = opcion.nombre },
                        label = { Text(opcion.nombre) },
                    )
                }
            }
            Button(
                onClick = {
                    elegido?.let {
                        onCrear(it.latitud, it.longitud, descripcion)
                        descripcion = ""
                        lugar = ""
                    }
                },
                enabled = !cargando && elegido != null && descripcion.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (cargando) "Enviando..." else "Despachar") }
        }
    }
}

@Composable
private fun TarjetaEmergencia(
    emergencia: EmergenciaDto,
    ambulancias: List<AmbulanciaDto>,
    cargando: Boolean,
    onCancelar: (Long) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                "#${emergencia.id} ${emergencia.estado.replace('_', ' ')}",
                style = MaterialTheme.typography.titleMedium,
            )
            emergencia.descripcion?.takeIf { it.isNotBlank() }?.let { Text(it) }
            ambulancias.find { it.id == emergencia.ambulanciaAsignadaId }?.let { Text("Ambulancia ${it.placa}") }
            emergencia.etaMinutos?.let { Text("Llegada estimada: ${it.roundToInt()} min") }
            emergencia.observacion?.takeIf { it.isNotBlank() }?.let { Text(it) }
            OutlinedButton(onClick = { onCancelar(emergencia.id) }, enabled = !cargando) { Text("Cancelar") }
        }
    }
}
