package ru.alarmtrade.specmp.core.ui.view.icon

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

private const val VIEWPORT = 24f
private const val LINE = 1.5f

private fun outlineIcon(name: String, vararg paths: String): ImageVector = ImageVector.Builder(
    name = name,
    defaultWidth = VIEWPORT.dp,
    defaultHeight = VIEWPORT.dp,
    viewportWidth = VIEWPORT,
    viewportHeight = VIEWPORT,
).apply {
    paths.forEach { path ->
        addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = LINE,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }
}.build()

internal val TrunkIcon: ImageVector by lazy {
    outlineIcon(
        "Trunk",
        "M9.4,18H3.5C3,18 2.6,17.6 2.6,17.1V8.4C2.6,7.9 3,7.5 3.5,7.5H11.5",
        "M11.5,7.5L20.5,2.8",
        "M11.5,7.5L20.2,12.2C20.7,12.5 21,13 21,13.6V17.2C21,17.6 20.6,18 20.2,18H18.6",
        "M14,18m-2.7,0a2.7,2.7 0,1 0,5.4 0a2.7,2.7 0,1 0,-5.4 0",
        "M5,10.2H10.4L14.4,12.6H5Z",
    )
}
