package pe.apio.mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * Forma "hoja" del rediseno: esquinas asimetricas (topStart, topEnd,
 * bottomEnd, bottomStart) en vez de un RoundedCornerShape parejo. Un solo
 * lugar con todos los radios del spec de Figma (Tokens 5:2) para que las
 * pantallas no hardcodeen numeros sueltos.
 */
object ApioShapes {
    /** Tarjeta grande (hospital, resumen, formulario). */
    val tarjeta = RoundedCornerShape(26.dp, 8.dp, 26.dp, 8.dp)

    /** Tarjeta chica de lista (fila de historial, chip grande). */
    val tarjetaChica = RoundedCornerShape(20.dp, 6.dp, 20.dp, 6.dp)

    /** Variante intermedia (buscador, campo de formulario). */
    val tarjetaMedia = RoundedCornerShape(22.dp, 8.dp, 22.dp, 8.dp)

    /** Botón primario (INICIAR RUTA, INGRESAR, ENVIAR AL HOSPITAL). */
    val boton = RoundedCornerShape(24.dp, 8.dp, 24.dp, 8.dp)

    /** Chip (privilegio, filtro, estado). */
    val chip = RoundedCornerShape(10.dp, 4.dp, 10.dp, 4.dp)

    /** Hoja inferior del mapa / navegación. */
    val hojaInferior = RoundedCornerShape(36.dp, 14.dp, 36.dp, 14.dp)

    /** Botón cuadrado de ícono (tráfico, micrófono). */
    val botonIcono = RoundedCornerShape(8.dp, 24.dp, 8.dp, 24.dp)

    /** Tab activo de la barra inferior. */
    val tabActivo = RoundedCornerShape(18.dp, 6.dp, 18.dp, 6.dp)

    /** Barra de navegación flotante completa. */
    val barraNav = RoundedCornerShape(28.dp, 10.dp, 28.dp, 10.dp)

    /** Avatar / inicial en forma de hoja (Perfil). */
    val avatar = RoundedCornerShape(34.dp, 10.dp, 34.dp, 10.dp)

    /** Burbuja de la IA en el reporte de voz (una esquina recta, "habla"). */
    val burbujaIa = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp)

    /** Burbuja del usuario (simétrica al revés de la de la IA). */
    val burbujaUsuario = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp)
}
