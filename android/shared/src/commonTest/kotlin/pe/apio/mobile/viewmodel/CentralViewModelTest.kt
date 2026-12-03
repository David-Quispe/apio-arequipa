package pe.apio.mobile.viewmodel

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pe.apio.mobile.modelo.AmbulanciaDto
import pe.apio.mobile.modelo.EmergenciaDto
import pe.apio.mobile.modelo.SesionDespacho
import pe.apio.mobile.red.DespachoApi
import pe.apio.mobile.red.DespachoApiException
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private class DespachoFalso(var rol: String = "DESPACHADOR") : DespachoApi {
    val lista = mutableListOf<EmergenciaDto>()

    override suspend fun login(email: String, password: String) =
        SesionDespacho(token = "t", id = 1, nombre = "Central", email = email, rol = rol)

    // Imita POST /auth/google: solo un token "valido" corresponde a un correo registrado.
    override suspend fun loginGoogle(idToken: String) =
        if (idToken == "valido") {
            SesionDespacho(token = "t", id = 1, nombre = "Central", email = "central@gmail.com", rol = rol)
        } else {
            throw DespachoApiException("Tu cuenta de Google no esta registrada en APIO", 401)
        }

    override suspend fun miAmbulancia(token: String): AmbulanciaDto = error("no se usa")

    override suspend fun ambulancias(token: String) = emptyList<AmbulanciaDto>()

    override suspend fun emergencias(token: String) = lista.toList()

    override suspend fun crearEmergencia(token: String, latitud: Double, longitud: Double, descripcion: String) =
        EmergenciaDto(
            id = lista.size + 1L, latitud = latitud, longitud = longitud,
            descripcion = descripcion, estado = "ASIGNADA",
        ).also { lista.add(it) }

    override suspend fun actualizarUbicacion(token: String, ambulanciaId: Long, latitud: Double, longitud: Double): AmbulanciaDto =
        error("no se usa")

    override suspend fun cambiarEstado(token: String, emergenciaId: Long, estado: String): EmergenciaDto {
        val i = lista.indexOfFirst { it.id == emergenciaId }
        lista[i] = lista[i].copy(estado = estado)
        return lista[i]
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class CentralViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val api = DespachoFalso()

    @BeforeTest
    fun preparar() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun limpiar() = Dispatchers.resetMain()

    @Test
    fun unConductorNoEntraALaCentral() = runTest(dispatcher) {
        api.rol = "CONDUCTOR"
        val vm = CentralViewModel(api)

        vm.iniciarSesion("conductor@apio.pe", "x")
        runCurrent()

        assertNull(vm.uiState.value.sesion)
    }

    @Test
    fun googleConCorreoNoRegistradoMuestraElMensajeDelServidor() = runTest(dispatcher) {
        val vm = CentralViewModel(api)

        vm.iniciarSesionGoogle("otro")
        runCurrent()

        assertNull(vm.uiState.value.sesion)
        assertEquals(false, vm.uiState.value.cargando)
        assertEquals("Tu cuenta de Google no esta registrada en APIO", vm.uiState.value.mensaje)
    }

    @Test
    fun googleConCorreoRegistradoEntraALaCentral() = runTest(dispatcher) {
        val vm = CentralViewModel(api)

        vm.iniciarSesionGoogle("valido")
        runCurrent()

        try {
            assertEquals("central@gmail.com", vm.uiState.value.sesion?.email)
        } finally {
            vm.cerrarSesion()
        }
    }

    @Test
    fun falloDelSelectorDeCuentasSeMuestraSinCrash() = runTest(dispatcher) {
        val vm = CentralViewModel(api)

        vm.mostrarError("No hay cuentas de Google en este telefono")

        assertNull(vm.uiState.value.sesion)
        assertEquals("No hay cuentas de Google en este telefono", vm.uiState.value.mensaje)
    }

    @Test
    fun crearYCancelarActualizaLaListaSinDuplicar() = runTest(dispatcher) {
        val vm = CentralViewModel(api)
        vm.iniciarSesion("despachador@apio.pe", "x")
        runCurrent()

        // el sondeo no termina solo: hay que cerrar sesion aunque falle un assert
        try {
            // doble toque: solo debe crearse una
            vm.crearEmergencia(-16.39, -71.53, "Choque")
            vm.crearEmergencia(-16.39, -71.53, "Choque")
            runCurrent()
            assertEquals(listOf("ASIGNADA"), vm.uiState.value.emergencias.map { it.estado })

            vm.cancelarEmergencia(1)
            runCurrent()
            assertEquals(listOf("CANCELADA"), vm.uiState.value.emergencias.map { it.estado })
        } finally {
            vm.cerrarSesion()
        }
    }
}
