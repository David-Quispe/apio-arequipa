package pe.apio.mobile.navegacion

/**
 * Rutas de [androidx.navigation.compose.NavHost] (ver App.kt). Un solo lugar
 * con los nombres de ruta para no repetir strings sueltos entre pantallas.
 */
object Rutas {
    const val LOGIN = "login"
    const val MAPA = "mapa"
    const val HOSPITALES = "hospitales"
    const val HISTORIAL = "historial"
    const val PERFIL = "perfil"
    const val DESPACHO = "despacho"
    const val CENTRAL = "central"
    const val CONFIGURACION = "configuracion"
    const val REPORTE_VOZ = "reporte_voz"

    /** [codigo] identifica al hospital (ver DetalleHospital) -- codigo IPRESS
     * si existe, o el nombre codificado si viene solo de OpenStreetMap. */
    const val DETALLE_HOSPITAL = "detalle_hospital/{codigo}"
    fun detalleHospital(codigo: String) = "detalle_hospital/$codigo"

    /** Tabs con barra de navegación inferior (spec: Mapa, Hospitales, Historial, Perfil). */
    val tabsPrincipales = listOf(MAPA, HOSPITALES, HISTORIAL, PERFIL)
}
