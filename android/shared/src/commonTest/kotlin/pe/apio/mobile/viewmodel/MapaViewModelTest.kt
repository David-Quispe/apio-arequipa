package pe.apio.mobile.viewmodel

import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pe.apio.mobile.datos.ApioRepository
import pe.apio.mobile.datos.CacheFalso
import pe.apio.mobile.datos.PreferenciasMapaEnMemoria
import pe.apio.mobile.modelo.LatLon
import pe.apio.mobile.ui.EstadoPantalla
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Pruebas de "app sin crashes": cada fallo de red/IA/cache debe terminar en
 * un estado de pantalla valido, nunca en una excepcion que tumbe la app. */
@OptIn(ExperimentalCoroutinesApi::class)
class MapaViewModelTest {

    private val api = ApiProgramable()
    private val cache = CacheFalso()

    @BeforeTest
    fun antes() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterTest
    fun despues() = Dispatchers.resetMain()

    private fun crear(cacheStore: pe.apio.mobile.datos.RutaCacheStore? = cache) =
        MapaViewModel(ApioRepository(api, cacheStore))

    @Test
    fun ruta_exitosa_muestra_exito_sin_registrar_traslado() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        val estado = vm.uiState.value.estado
        assertIs<EstadoPantalla.Exito>(estado)
        assertEquals(HOSPITAL_PRUEBA.nombre, estado.ruta.destino.nombre)
        // Solo mirar la ruta no es un traslado.
        assertEquals(0, cache.traslados.size)
        vm.viewModelScope.cancel()
    }

    @Test
    fun al_reabrir_la_app_retoma_el_traslado_a_medias() = runTest {
        val prefs = PreferenciasMapaEnMemoria()
        val antes = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            antes.seleccionarHospital(HOSPITAL_PRUEBA)
            runCurrent()
            // "Ir ahora": el viaje empieza con el primer punto GPS real
            antes.actualizarUbicacionReal(LatLon(-16.30, -71.60))
            runCurrent()
        } finally {
            antes.viewModelScope.cancel()
        }

        // "Android cerro la app": un ViewModel nuevo con las mismas preferencias y Room.
        val despues = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            val estado = despues.uiState.value.estado
            assertIs<EstadoPantalla.Exito>(estado)
            assertEquals(HOSPITAL_PRUEBA.nombre, estado.ruta.destino.nombre)
            assertTrue(despues.uiState.value.trasladoRetomado)
        } finally {
            despues.viewModelScope.cancel()
        }
    }

    @Test
    fun solo_mirar_la_ruta_no_deja_nada_que_retomar() = runTest {
        val prefs = PreferenciasMapaEnMemoria()
        val antes = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            antes.seleccionarHospital(HOSPITAL_PRUEBA)
            runCurrent()
        } finally {
            antes.viewModelScope.cancel()
        }

        val despues = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            assertIs<EstadoPantalla.Vacio>(despues.uiState.value.estado)
        } finally {
            despues.viewModelScope.cancel()
        }
    }

    @Test
    fun terminar_el_viaje_no_deja_nada_que_retomar() = runTest {
        val prefs = PreferenciasMapaEnMemoria()
        val antes = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            antes.seleccionarHospital(HOSPITAL_PRUEBA)
            runCurrent()
            antes.cerrarPanel()
            runCurrent()
        } finally {
            antes.viewModelScope.cancel()
        }

        val despues = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            assertIs<EstadoPantalla.Vacio>(despues.uiState.value.estado)
        } finally {
            despues.viewModelScope.cancel()
        }
    }

    @Test
    fun el_paramedico_queda_recordado_hasta_cambiar_de_rol() = runTest {
        val prefs = PreferenciasMapaEnMemoria()
        val primera = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            primera.recordarParamedico(true)
            runCurrent()
        } finally {
            primera.viewModelScope.cancel()
        }

        val segunda = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            assertTrue(segunda.uiState.value.paramedicoRecordado)
            segunda.recordarParamedico(false)
            // cambia al toque, sin esperar a que se guarde
            assertEquals(false, segunda.uiState.value.paramedicoRecordado)
            runCurrent()
        } finally {
            segunda.viewModelScope.cancel()
        }

        val tercera = MapaViewModel(ApioRepository(api, cache), prefs)
        try {
            runCurrent()
            assertEquals(false, tercera.uiState.value.paramedicoRecordado)
        } finally {
            tercera.viewModelScope.cancel()
        }
    }

    @Test
    fun el_gps_real_registra_un_solo_traslado_por_viaje() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        // Dos puntos GPS lejos del hospital: un solo traslado.
        vm.actualizarUbicacionReal(LatLon(-16.30, -71.60))
        runCurrent()
        vm.actualizarUbicacionReal(LatLon(-16.31, -71.60))
        runCurrent()

        assertEquals(1, cache.traslados.size)
        vm.viewModelScope.cancel()
    }

    @Test
    fun sin_red_y_sin_cache_la_pantalla_queda_en_error_sin_crash() = runTest {
        api.errorRuta = RuntimeException("Sin conexion")
        val vm = crear(cacheStore = null)
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        val estado = vm.uiState.value.estado
        assertIs<EstadoPantalla.Error>(estado)
        assertEquals("Sin conexion", estado.mensaje)
        vm.viewModelScope.cancel()
    }

    @Test
    fun sin_red_pero_con_ruta_en_cache_se_muestra_la_cacheada() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        api.errorRuta = RuntimeException("Sin conexion")
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        assertIs<EstadoPantalla.Exito>(vm.uiState.value.estado)
        vm.viewModelScope.cancel()
    }

    @Test
    fun si_falla_el_trafico_el_panel_no_se_cae() = runTest {
        api.errorTrafico = RuntimeException("TomTom caido")
        val vm = crear()
        runCurrent()

        assertTrue(vm.uiState.value.trafico.isEmpty())
        assertIs<EstadoPantalla.Vacio>(vm.uiState.value.estado)
        vm.viewModelScope.cancel()
    }

    @Test
    fun si_falla_la_ia_se_oculta_la_tarjeta_y_no_hay_error() = runTest {
        api.errorIa = RuntimeException("Gemini sin cuota")
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        assertIs<EstadoPantalla.Exito>(vm.uiState.value.estado)
        assertEquals(EstadoRecomendacion.NoDisponible, vm.uiState.value.recomendacion)
        vm.viewModelScope.cancel()
    }

    @Test
    fun si_funciona_la_ia_se_guarda_el_texto() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        assertEquals(EstadoRecomendacion.Lista(api.textoIa), vm.uiState.value.recomendacion)
        vm.viewModelScope.cancel()
    }

    @Test
    fun si_room_falla_la_ruta_se_muestra_igual() = runTest {
        val vm = crear(cacheStore = CacheRoto())
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        assertIs<EstadoPantalla.Exito>(vm.uiState.value.estado)
        vm.viewModelScope.cancel()
    }

    @Test
    fun mover_el_origen_borra_la_ruta_activa() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        val nuevo = LatLon(-16.39, -71.54)
        vm.moverOrigen(nuevo)

        assertEquals(nuevo, vm.uiState.value.origen)
        assertIs<EstadoPantalla.Vacio>(vm.uiState.value.estado)
        assertNull(vm.uiState.value.riesgo)
        vm.viewModelScope.cancel()
    }

    @Test
    fun cerrar_panel_vuelve_a_vacio() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        vm.cerrarPanel()

        assertIs<EstadoPantalla.Vacio>(vm.uiState.value.estado)
        vm.viewModelScope.cancel()
    }

    @Test
    fun al_llegar_al_hospital_con_el_gps_se_cierra_el_traslado() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        vm.actualizarUbicacionReal(HOSPITAL_PRUEBA.posicion)

        assertEquals(HOSPITAL_PRUEBA.nombre, vm.uiState.value.llegadaA)
        assertIs<EstadoPantalla.Vacio>(vm.uiState.value.estado)

        vm.confirmarLlegada()
        assertNull(vm.uiState.value.llegadaA)
        vm.viewModelScope.cancel()
    }

    @Test
    fun el_gps_lejos_del_hospital_no_cierra_la_ruta() = runTest {
        val vm = crear()
        runCurrent()
        vm.seleccionarHospital(HOSPITAL_PRUEBA)
        runCurrent()

        vm.actualizarUbicacionReal(LatLon(-16.38, -71.55))
        runCurrent()

        assertNull(vm.uiState.value.llegadaA)
        assertIs<EstadoPantalla.Exito>(vm.uiState.value.estado)
        vm.viewModelScope.cancel()
    }
}
