package pe.apio.mobile.ui.theme

import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Logo de APIO: una hoja verde "apio" con una linea de pulso cardiaco
 * oscura cruzandola. Mismo diseno que el icono de la app (ver
 * androidApp/res/drawable-v24/ic_launcher_foreground.xml), como
 * ImageVector para usarlo dentro de la UI (bienvenida, login, perfil).
 */
val ApioLogo: ImageVector by lazy {
    ImageVector.Builder(
        name = "apio_logo",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        // la hoja
        addPath(
            pathData = addPathNodes(
                "M12,4 C17,5 18.5,9 18.5,13 C18.5,17.5 15.5,20 12,20 " +
                    "C8.5,20 5.5,17.5 5.5,13 C5.5,9 7,5 12,4 Z",
            ),
            fill = SolidColor(Apio),
        )
        // el pulso que la cruza
        addPath(
            pathData = addPathNodes("M5,13 L8.5,13 L10,9.5 L12,16 L14,10.5 L15.5,13 L19,13"),
            fill = null,
            stroke = SolidColor(Forest),
            strokeLineWidth = 1.4f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }.build()
}
