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

internal fun outlineIcon(name: String, vararg paths: String, autoMirror: Boolean = false): ImageVector =
    strokeLayer(name, LINE, *paths, autoMirror = autoMirror)

internal fun strokeLayer(name: String, line: Float, vararg paths: String, autoMirror: Boolean = false): ImageVector =
    vectorOf(name, autoMirror) {
        paths.forEach { path ->
            addPath(
                pathData = addPathNodes(path),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = line,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }

internal fun filledOutlineIcon(name: String, path: String): ImageVector = vectorOf(name) {
    addPath(
        pathData = addPathNodes(path),
        fill = SolidColor(Color.Black),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = LINE,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )
}

internal fun fillLayer(name: String, vararg paths: String): ImageVector = vectorOf(name) {
    paths.forEach { path -> addPath(pathData = addPathNodes(path), fill = SolidColor(Color.Black)) }
}

private fun vectorOf(name: String, autoMirror: Boolean = false, block: ImageVector.Builder.() -> Unit): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = VIEWPORT.dp,
        defaultHeight = VIEWPORT.dp,
        viewportWidth = VIEWPORT,
        viewportHeight = VIEWPORT,
        autoMirror = autoMirror,
    ).apply(block).build()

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

internal val DoorIcon: ImageVector by lazy {
    outlineIcon(
        "Door",
        "M5.5,20H18.5C19.1,20 19.5,19.6 19.5,19V5C19.5,4.4 19.1,4 18.5,4H11.2" +
            "C10.9,4 10.6,4.1 10.4,4.4L5.2,10.7C5.1,10.9 5,11.1 5,11.3V19.5" +
            "C5,19.8 5.2,20 5.5,20Z",
        "M7.6,10.5L11.6,5.8H17.8V10.5Z",
        "M14.5,13.5H17",
    )
}

internal val HoodIcon: ImageVector by lazy {
    outlineIcon(
        "Hood",
        "M14.6,18H20.5C21,18 21.4,17.6 21.4,17.1V8.4C21.4,7.9 21,7.5 20.5,7.5H16.4L12.6,10.6",
        "M12.6,10.6L4.2,5.4",
        "M12.6,10.6L3.9,11.6C3.4,11.7 3,12.1 3,12.7V17.1C3,17.6 3.4,18 3.9,18H5.4",
        "M7.3,18A2.7,2.7 0 1,0 12.7,18A2.7,2.7 0 1,0 7.3,18Z",
        "M15.9,9.9H19.4V12.4H13.8Z",
    )
}

internal val IgnitionIcon: ImageVector by lazy {
    outlineIcon(
        "Ignition",
        "M5.5,7.5H7.5A3,3 0 0,1 10.5,10.5V13.5A3,3 0 0,1 7.5,16.5H5.5A3,3 0 0,1 2.5,13.5" +
            "V10.5A3,3 0 0,1 5.5,7.5Z",
        "M5,12A1.5,1.5 0 1,0 8,12A1.5,1.5 0 1,0 5,12Z",
        "M10.5,10.5H20L21.5,12L20,13.5H10.5",
    )
}

internal val BrakePedalIcon: ImageVector by lazy {
    outlineIcon(
        "BrakePedal",
        "M14.5,4.5A1.5,1.5 0 1,0 17.5,4.5A1.5,1.5 0 1,0 14.5,4.5Z",
        "M15.2,5.8L12.5,13.5",
        "M8,13.5H15A2,2 0 0,1 17,15.5V17.5A2,2 0 0,1 15,19.5H8A2,2 0 0,1 6,17.5V15.5A2,2 0 0,1 8,13.5Z",
        "M8.5,16.5H14.5",
    )
}

internal val HandbrakeIcon: ImageVector by lazy {
    outlineIcon(
        "Handbrake",
        "M5.5,15.3A1.5,1.5 0 1,0 8.5,15.3A1.5,1.5 0 1,0 5.5,15.3Z",
        "M8.2,14.4L12.95,10.94",
        "M13.31,8.70L18.00,5.29A1.6,1.6 0 0,1 20.24,5.65L20.24,5.65" +
            "A1.6,1.6 0 0,1 19.88,7.88L15.19,11.29A1.6,1.6 0 0,1 12.95,10.94L12.95,10.94" +
            "A1.6,1.6 0 0,1 13.31,8.70Z",
        "M3.5,19.5H13",
        "M7,16.8V19.5",
    )
}

internal val GearIcon: ImageVector by lazy {
    outlineIcon(
        "Gear",
        "M6,6V18",
        "M18,6V18",
        "M12,6V9.4",
        "M12,14.6V18",
        "M6,12H9.4",
        "M14.6,12H18",
        "M9.4,12A2.6,2.6 0 1,0 14.6,12A2.6,2.6 0 1,0 9.4,12Z",
    )
}

internal val ParkingLightsIcon: ImageVector by lazy {
    outlineIcon(
        "ParkingLights",
        "M10,8.5V15.5A3.5,3.5 0 0,1 10,8.5Z",
        "M5,9.2L3,8.2",
        "M4.8,12H2.6",
        "M5,14.8L3,15.8",
        "M14,8.5V15.5A3.5,3.5 0 0,0 14,8.5Z",
        "M19,9.2L21,8.2",
        "M19.2,12H21.4",
        "M19,14.8L21,15.8",
    )
}

internal val ShockIcon: ImageVector by lazy {
    outlineIcon(
        "Shock",
        "M2.5,12H6L8,7L11,17.5L13.5,8.5L15.5,14L17,12H21.5",
    )
}

internal val ExtraSensorIcon: ImageVector by lazy {
    outlineIcon(
        "ExtraSensor",
        "M10,12A2,2 0 1,0 14,12A2,2 0 1,0 10,12Z",
        "M8.2,8.2A5.4,5.4 0 0,0 8.2,15.8",
        "M5.3,5.3A9.5,9.5 0 0,0 5.3,18.7",
        "M15.8,8.2A5.4,5.4 0 0,1 15.8,15.8",
        "M18.7,5.3A9.5,9.5 0 0,1 18.7,18.7",
    )
}

internal val MotionIcon: ImageVector by lazy {
    outlineIcon(
        "Motion",
        "M11.7,4.5A1.8,1.8 0 1,0 15.3,4.5A1.8,1.8 0 1,0 11.7,4.5Z",
        "M12.5,8L10.5,14L7.5,20.5",
        "M10.5,14L13.5,16.5L14,20.5",
        "M7.5,11.5L9.8,8.6L12.5,8L15,11L17.5,11.5",
    )
}

internal val TiltIcon: ImageVector by lazy {
    outlineIcon(
        "Tilt",
        "M2.5,19.6H21.5",
        "M6.17,18.21L5.28,18.40C4.99,18.46 4.64,18.23 4.57,17.94L3.91,14.81" +
            "C3.80,14.32 4.11,13.84 4.60,13.74L6.85,13.26L8.57,9.83L13.27,8.83L16.24,11.27" +
            "L17.51,11.00C18.00,10.89 18.48,11.20 18.58,11.69L19.25,14.82" +
            "C19.31,15.11 19.08,15.47 18.78,15.53L17.90,15.72",
        "M9.69,17.47L14.38,16.47",
        "M6.17,18.21A1.8,1.8 0 1,0 9.69,17.47A1.8,1.8 0 1,0 6.17,18.21Z",
        "M14.38,16.47A1.8,1.8 0 1,0 17.90,15.72A1.8,1.8 0 1,0 14.38,16.47Z",
    )
}

internal val ArmedIcon: ImageVector by lazy {
    outlineIcon(
        "Armed",
        "M12,3L19,5.8V11.2C19,15.6 16.1,19.3 12,21C7.9,19.3 5,15.6 5,11.2V5.8Z",
        "M9,12L11.2,14.2L15.2,10",
    )
}

internal val EngineIcon: ImageVector by lazy {
    outlineIcon(
        "Engine",
        "M6,10H8.5L10,8H15.5L17,10V12H19V10H21V17.5H19V15.5H17V17L15.5,19H10.5L8.5,17H6Z",
        "M3.5,10.5V17",
        "M3.5,13.75H6",
        "M10.5,8V5.5",
        "M8.5,5.5H14.5",
        "M12.5,5.5V8",
    )
}

internal val BatteryIcon: ImageVector by lazy {
    outlineIcon(
        "Battery",
        "M4.5,8H19.5A1.5,1.5 0 0,1 21,9.5V17.5A1.5,1.5 0 0,1 19.5,19H4.5" +
            "A1.5,1.5 0 0,1 3,17.5V9.5A1.5,1.5 0 0,1 4.5,8Z",
        "M6.5,8V6H9V8",
        "M15,8V6H17.5V8",
        "M6,13.5H9",
        "M7.5,12V15",
        "M15,13.5H18",
    )
}

internal val ThermometerIcon: ImageVector by lazy {
    outlineIcon(
        "Thermometer",
        "M10,14.2V5C10,3.9 10.9,3 12,3C13.1,3 14,3.9 14,5V14.2A4,4 0 1,1 10,14.2Z",
        "M12,15.5V8",
        "M16.5,6H18.5",
        "M16.5,9H18.5",
        "M16.5,12H18.5",
    )
}

internal val GaugeIcon: ImageVector by lazy {
    outlineIcon(
        "Gauge",
        "M4.64,17.75A8.5,8.5 0 1,1 19.36,17.75",
        "M12,13.5L15.5,9",
        "M10.7,13.5A1.3,1.3 0 1,0 13.3,13.5A1.3,1.3 0 1,0 10.7,13.5Z",
        "M6.5,13.5H7.5",
        "M16.5,13.5H17.5",
        "M12,7V8",
    )
}

internal const val ALARM_UNIT_BODY =
    "M10.28,6.59L11,4.1Q12,3.8 13,4.1L13.72,6.59L20,7.5Q21,7.65 21.05,8.6C21.2,12 21,16 20.5,19.1" +
        "Q20.3,20.1 19.4,20.1H15.3L14.55,18.3H9.45L8.7,20.1H4.6Q3.7,20.1 3.5,19.1C3,16 2.8,12 2.95,8.6" +
        "Q3,7.65 4,7.5Z"
internal const val ALARM_UNIT_BAND = "M3.3,16.5H20.7"
internal const val ALARM_UNIT_SKIRT = "M10.28,6.59C10.5,7.6 11.2,8.9 12,8.9C12.8,8.9 13.5,7.6 13.72,6.59"

internal val AlarmUnitIcon: ImageVector by lazy {
    outlineIcon("AlarmUnit", ALARM_UNIT_BODY, ALARM_UNIT_BAND, ALARM_UNIT_SKIRT)
}

internal const val IMMOBILIZER_BODY = "M7.8,4.2Q12,3.4 16.2,4.2V19.5Q12,20.3 7.8,19.5Z"
internal const val IMMOBILIZER_EDGE = "M9.2,4V14.6Q9.2,15.8 7.8,16"
internal const val IMMOBILIZER_LIP = "M7.8,18.6Q12,19.3 16.2,18.6"

internal val ImmobilizerIcon: ImageVector by lazy {
    outlineIcon("Immobilizer", IMMOBILIZER_BODY, "M10.6,4V5.6", "M13.4,4V5.6", IMMOBILIZER_EDGE, IMMOBILIZER_LIP)
}
