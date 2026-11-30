package pe.apio.mobile.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.SesionStore
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.Hospital
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.red.DespachoApi
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private class ConductorFalso : DespachoApi {
    var emergencia: EmergenciaDto? =
        EmergenciaDto(id = 7, latitud = -16.40, longitud = -71.54, estado = "ASIGNADA", ambulanciaAsignadaId = 1)

    override suspend fun login(email: String, password: String) =
        SesionDespacho(token = "t", id = 1, nombre = "Conductor", email = email, rol = "CONDUCTOR")

    override suspend fun miAmbulancia(token: String) =
        AmbulanciaDto(id = 1, placa = "AQP-101", tipo = "II", estado = "ASIGNADA", latitud = -16.39, longitud = -71.53)

    override suspend fun ambulancias(token: String) = emptyList<AmbulanciaDto>()

    override suspend fun emergencias(token: String) = listOfNotNull(emergencia)

    override suspend fun crearEmergencia(token: String, latitud: Double, longitud: Double, descripcion: String): EmergenciaDto =
        error("no se usa")

    var envios = 0

    override suspend fun actualizarUbicacion(token: String, ambulanciaId: Long, latitud: Double, longitud: Double) =
        miAmbulancia(token).also { envios++ }

    override suspend fun cambiarEstado(token: String, emergenciaId: Long, estado: String): EmergenciaDto =
        emergencia!!.copy(estado = estado).also { emergencia = it.takeIf { e -> e.estado != "ATENDIDA" } }
}

@OptIn(ExperimentalCoroutinesApi::class)
class DespachoViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val api = ConductorFalso()

    @BeforeTest
    fun preparar() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun conElGpsActivoSigueEnviandoAunqueNoSeMuevaHastaDetenerlo() = runTest(dispatcher) {
        val vm = DespachoViewModel(api)
        vm.iniciarSesion("conductor@apio.pe", "x")
        runCurrent()
        try {
            vm.seguimiento(true)
            vm.reportarUbicacion(-16.39, -71.53)
            runCurrent()
            advanceTimeBy(LATIDO_UBICACION_MS * 3 + 1)
            assertEquals(4, api.envios)

            vm.seguimiento(false)
            advanceTimeBy(LATIDO_UBICACION_MS * 3)
            assertEquals(4, api.envios)
        } finally {
            vm.cerrarSesion()
        }
    }

    @Test
    fun recuerdaLaSesionHastaCerrarla() = runTest(dispatcher) {
        val almacen = object : SesionStore {
            var guardada: SesionDespacho? = null
            override fun leer() = guardada
            override fun guardar(sesion: SesionDespacho) { guardada = sesion }
            override fun borrar() { guardada = null }
        }
        val primero = DespachoViewModel(api, sesiones = almacen)
        primero.iniciarSesion("conductor@apio.pe", "x")
        runCurrent()
        // otra apertura de la app
        val segundo = DespachoViewModel(api, sesiones = almacen)
        try {
            runCurrent()
            assertEquals("t", segundo.uiState.value.sesion?.token)
            assertEquals("AQP-101", segundo.uiState.value.ambulancia?.placa)
            segundo.cerrarSesion()
            assertNull(almacen.guardada)
        } finally {
            primero.cerrarSesion()
            segundo.cerrarSesion()
        }
    }

    @Test
    fun encuentraElHospitalBaseAunqueElNombreVarie() {
        val lista = listOf(
            Hospital("HOSPITAL GOYENECHE", "MINSA", LatLon(0.0, 0.0)),
            Hospital("HOSPITAL REGIONAL HONORIO DELGADO ESPINOZA", "MINSA", LatLon(1.0, 1.0)),
        )

        assertEquals(lista[1], buscarHospitalBase("Hospital Honorio Delgado Espinoza", lista))
        assertNull(buscarHospitalBase("Hospital Yanahuara", lista))
    }

    @Test
    fun alRecibirEmergenciaCalculaLaRutaAlPacienteYLaQuitaAlTerminar() = runTest(dispatcher) {
        val vm = DespachoViewModel(api, ApioRepository(ApiProgramable()))
        vm.iniciarSesion("conductor@apio.pe", "x")
        runCurrent()

        // el sondeo no termina solo: hay que cerrar sesion aunque falle un assert
        try {
            assertEquals(LatLon(-16.40, -71.54), vm.uiState.value.destino)
            assertNotNull(vm.uiState.value.camino)

            vm.avanzar("ATENDIDA")
            runCurrent()

            assertNull(vm.uiState.value.destino)
            assertNull(vm.uiState.value.camino)
        } finally {
            vm.cerrarSesion()
        }
    }
}
