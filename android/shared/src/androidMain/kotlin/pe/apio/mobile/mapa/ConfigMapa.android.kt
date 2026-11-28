package pe.apio.mobile.mapa

/**
 * Configuracion del mapa que :shared no puede saber por si solo. La clave de
 * MapTiler sale de local.properties -> BuildConfig del modulo androidApp, y
 * MainActivity la deja aqui al arrancar (antes de dibujar el mapa).
 */
object ConfigMapa {
    var claveMapTiler: String = ""

    // Clave de TomTom (Traffic Flow Tiles). Tambien sale de local.properties
    // -> BuildConfig; MainActivity la deja aqui igual que la de MapTiler.
    var claveTomTom: String = ""

    /**
     * URL del estilo vectorial segun el tema. Con clave se usa MapTiler
     * (streets-v2 y su variante oscura); sin clave se cae a OpenFreeMap, que
     * no la necesita, para que el mapa nunca quede en blanco.
     */
    fun urlEstilo(oscuro: Boolean): String {
        val clave = claveMapTiler.trim()
        if (clave.isEmpty()) {
            return if (oscuro) {
                "https://tiles.openfreemap.org/styles/dark"
            } else {
                "https://tiles.openfreemap.org/styles/liberty"
            }
        }
        val estilo = if (oscuro) "streets-v2-dark" else "streets-v2"
        return "https://api.maptiler.com/maps/$estilo/style.json?key=$clave"
    }

    /**
     * Plantilla {z}/{x}/{y} de los Traffic Flow (raster) Tiles de TomTom
     * (docs.tomtom.com/traffic-api/.../traffic-flow/raster-flow-tiles).
     * "relative0" pinta la velocidad relativa al flujo libre (verde/naranja/
     * rojo), que es justo lo que se quiere mostrar sobre el mapa.
     *
     * null si no hay clave en local.properties: el boton de trafico del
     * mapa queda sin efecto, sin que la app se caiga (mismo criterio que la
     * recomendacion de Gemini sin GEMINI_API_KEY).
     */
    fun urlTilesTrafico(oscuro: Boolean): String? {
        val clave = claveTomTom.trim()
        if (clave.isEmpty()) return null
        val estilo = if (oscuro) "relative0-dark" else "relative0"
        return "https://api.tomtom.com/traffic/map/4/tile/flow/$estilo/{z}/{x}/{y}.png?key=$clave&tileSize=256"
    }
}
