package pe.apio.mobile.ui.pantallas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import pe.apio.mobile.ui.IconosApio
import pe.apio.mobile.ui.componentes.ApioToggle
import pe.apio.mobile.ui.componentes.FilaAjuste
import pe.apio.mobile.ui.componentes.GrupoAjustes
import pe.apio.mobile.ui.theme.ApioColors
import pe.apio.mobile.viewmodel.MapaUiState

/**
 * Pantalla "09 · Configuración" del rediseño. Cada toggle persiste con
 * DataStore (ver [pe.apio.mobile.datos.PreferenciasMapa]); los que de verdad
 * cambian el comportamiento de la app están anotados abajo, el resto queda
 * guardado pero todavía sin un efecto real (ver informe final de la fase).
 */
@Composable
fun PantallaConfiguracion(
    uiState: MapaUiState,
    onVolver: () -> Unit,
    onAlternarTrafico: () -> Unit,
    onAlternarMapa3D: () -> Unit,
    onAlternarCentros: () -> Unit,
    onAlternarReporteVoz: () -> Unit,
    onAlternarVozAsistente: () -> Unit,
    onAlternarIdiomaVoz: () -> Unit,
    onAlternarAvisoContraflujo: () -> Unit,
    onAlternarAvisoCruceRojo: () -> Unit,
    onAlternarSirena: () -> Unit,
    onAlternarAhorroDatos: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onVolver) {
                Icon(IconosApio.Cerrar, contentDescription = "Volver", tint = ApioColors.texto)
            }
            Text("Configuración", style = MaterialTheme.typography.headlineSmall, color = ApioColors.texto)
        }
        Spacer(Modifier.height(16.dp))

        GrupoAjustes(
            "Mapa y tráfico",
            modifier = Modifier.fillMaxWidth(),
            filas = listOf(
                {
                    FilaAjuste(
                        IconosApio.Trafico,
                        "Tráfico en vivo",
                        "Capa de TomTom Traffic Flow sobre el mapa",
                    ) { ApioToggle(uiState.traficoActivo, { onAlternarTrafico() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Mapa,
                        "Mapa 3D",
                        "Cámara inclinada también en planificación",
                    ) { ApioToggle(uiState.mapa3DActivo, { onAlternarMapa3D() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Hospital,
                        "Centros de salud",
                        "Mostrar puestos y centros sin emergencia",
                    ) { ApioToggle(uiState.verTodosLosCentros, { onAlternarCentros() }) }
                },
            ),
        )

        Spacer(Modifier.height(20.dp))
        GrupoAjustes(
            "Voz e IA",
            modifier = Modifier.fillMaxWidth(),
            filas = listOf(
                {
                    FilaAjuste(
                        IconosApio.Microfono,
                        "Reporte por voz",
                        "Botón de micrófono para el reporte prehospitalario",
                        colorIcono = ApioColors.mint,
                    ) { ApioToggle(uiState.reporteVozActivo, { onAlternarReporteVoz() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Ia,
                        "Voz del asistente",
                        "Avisos hablados en el modo conducción",
                        colorIcono = ApioColors.mint,
                    ) { ApioToggle(uiState.vozAsistenteActivo, { onAlternarVozAsistente() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Check,
                        "Idioma de voz",
                        "Español (Perú)",
                        colorIcono = ApioColors.mint,
                    ) {}
                },
            ),
        )

        Spacer(Modifier.height(20.dp))
        GrupoAjustes(
            "Privilegios legales",
            modifier = Modifier.fillMaxWidth(),
            filas = listOf(
                {
                    FilaAjuste(
                        IconosApio.Alerta,
                        "Aviso de contraflujo",
                        "Mostrar el chip cuando la ruta usa contraflujo",
                        colorIcono = ApioColors.amber,
                    ) { ApioToggle(uiState.avisoContraflujo, { onAlternarAvisoContraflujo() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Alerta,
                        "Aviso de cruce en rojo",
                        "Mostrar el chip cuando la ruta cruza en rojo",
                        colorIcono = ApioColors.amber,
                    ) { ApioToggle(uiState.avisoCruceRojo, { onAlternarAvisoCruceRojo() }) }
                },
                {
                    FilaAjuste(
                        IconosApio.Emergencia,
                        "Sirena sincronizada",
                        "Sin hardware compatible todavía",
                        colorIcono = ApioColors.amber,
                    ) { ApioToggle(uiState.sirenaSincronizada, { onAlternarSirena() }) }
                },
            ),
        )

        Spacer(Modifier.height(20.dp))
        GrupoAjustes(
            "Aplicación",
            modifier = Modifier.fillMaxWidth(),
            filas = listOf(
                {
                    FilaAjuste(
                        IconosApio.Historial,
                        "Ahorro de datos",
                        "Reduce la frecuencia de actualización (próximamente)",
                    ) { ApioToggle(uiState.ahorroDatos, { onAlternarAhorroDatos() }) }
                },
            ),
        )
        Spacer(Modifier.height(32.dp))
    }
}
