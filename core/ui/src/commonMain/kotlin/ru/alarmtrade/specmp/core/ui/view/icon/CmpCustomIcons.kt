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
        "M2.5,12C2.5,14.49 4.51,16.5 7,16.5C9.49,16.5 11.5,14.49 11.5,12C11.5,9.51 9.49,7.5 7,7.5" +
            "C4.51,7.5 2.5,9.51 2.5,12Z",
        "M4.75,12C4.75,12.69 5.31,13.25 6,13.25C6.69,13.25 7.25,12.69 7.25,12C7.25,11.31 6.69,10.75 6,10.75" +
            "C5.31,10.75 4.75,11.31 4.75,12Z",
        "M11.5,10.75L20.25,10.75L21.5,12L20.25,13.25L19.25,13.25L19.25,15L17.5,15L17.5,13.25L16.25,13.25" +
            "L16.25,15L14.5,15L14.5,13.25L11.5,13.25",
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
        "M6,12C6,15.31 8.69,18 12,18C15.31,18 18,15.31 18,12C18,8.69 15.31,6 12,6C8.69,6 6,8.69 6,12Z",
        "M10.5,15.25L10.5,8.75L12.75,8.75C13.85,8.75 14.75,9.65 14.75,10.75C14.75,11.85 13.85,12.75 12.75,12.75" +
            "L10.5,12.75",
        "M4.6,6.5C2.01,9.71 2.01,14.29 4.6,17.5",
        "M19.4,6.5C21.99,9.71 21.99,14.29 19.4,17.5",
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
        "M10,6.79L13.39,3.4C13.78,3 14.41,3 14.8,3.4L15.8,4.39C16.18,4.77 16.18,5.41 15.8,5.8L12.4,9.2" +
            "C12.01,9.58 11.37,9.58 10.99,9.2L10,8.2C9.6,7.81 9.6,7.18 10,6.79Z",
        "M14.09,7.49L20.6,14",
        "M8.32,10.34L9.2,11.83L10.73,11.02L10.11,12.64L11.7,13.32L10.05,13.85L10.5,15.52L9.06,14.56L8.04,15.95" +
            "L7.89,14.23L6.17,14.3L7.42,13.11L6.29,11.8L8,12.04L8.32,10.34Z",
        "M12.97,11.43L14.79,13.48L12.77,15.33L12.31,18.04L9.6,17.61L7.2,18.94L5.84,16.55L3.31,15.5L4.33,12.96",
    )
}

internal val ExtraSensorIcon: ImageVector by lazy {
    outlineIcon(
        "ExtraSensor",
        "M8.5,5.5L12,2L15.5,5.5",
        "M8.5,18.5L12,22L15.5,18.5",
        "M5.5,8.5L2,12L5.5,15.5",
        "M18.5,8.5L22,12L18.5,15.5",
        "M10.5,7.5L12,6L13.5,7.5",
        "M10.5,16.5L12,18L13.5,16.5",
        "M7.5,10.5L6,12L7.5,13.5",
        "M16.5,10.5L18,12L16.5,13.5",
        "M10.9,12C10.9,12.39 11.11,12.76 11.45,12.95C11.79,13.15 12.21,13.15 12.55,12.95" +
            "C12.89,12.76 13.1,12.39 13.1,12C13.1,11.61 12.89,11.24 12.55,11.05C12.21,10.85 11.79,10.85 11.45,11.05" +
            "C11.11,11.24 10.9,11.61 10.9,12Z",
    )
}

internal val MotionIcon: ImageVector by lazy {
    outlineIcon(
        "Motion",
        "M5.71,13.51L4.45,13.51C3.91,13.51 3.55,13.15 3.55,12.61L3.55,10C3.55,9.55 3.82,9.19 4.27,9.1L6.61,8.56" +
            "L8.59,5.5C8.86,5.14 9.31,4.87 9.76,4.87L13.99,4.87C14.44,4.87 14.8,5.05 15.07,5.41L17.41,8.56" +
            "L19.03,8.92C19.48,9.01 19.75,9.37 19.75,9.82L19.75,12.61C19.75,13.15 19.39,13.51 18.85,13.51" +
            "L17.59,13.51",
        "M9.49,13.51L13.81,13.51",
        "M5.71,13.51C5.71,14.19 6.07,14.81 6.65,15.15C7.24,15.48 7.96,15.48 8.55,15.15" +
            "C9.13,14.81 9.49,14.19 9.49,13.51C9.49,12.83 9.13,12.21 8.55,11.87C7.96,11.54 7.24,11.54 6.65,11.87" +
            "C6.07,12.21 5.71,12.83 5.71,13.51Z",
        "M13.81,13.51C13.81,14.55 14.66,15.4 15.7,15.4C16.74,15.4 17.59,14.55 17.59,13.51" +
            "C17.59,12.47 16.74,11.62 15.7,11.62C14.66,11.62 13.81,12.47 13.81,13.51Z",
        "M6.61,8.56L17.41,8.56",
        "M11.83,4.87L11.83,8.56",
        "M4,20L19.25,20",
        "M17.25,18L19.25,20L17.25,22",
    )
}

internal val TiltIcon: ImageVector by lazy {
    outlineIcon(
        "Tilt",
        "M4.96,18.18L3.88,18.45C3.41,18.56 3.02,18.33 2.91,17.86L2.35,15.61C2.25,15.23 2.4,14.86 2.77,14.68" +
            "L4.68,13.71L5.72,10.65C5.88,10.28 6.21,9.95 6.6,9.85L10.25,8.94C10.64,8.85 10.98,8.92 11.29,9.18" +
            "L13.99,11.39L15.46,11.35C15.87,11.33 16.18,11.59 16.28,11.97L16.88,14.38" +
            "C17,14.85 16.76,15.23 16.3,15.35L15.21,15.62",
        "M8.22,17.36L11.95,16.43",
        "M4.96,18.18C5.11,18.76 5.55,19.22 6.13,19.38C6.71,19.55 7.33,19.4 7.76,18.98" +
            "C8.19,18.56 8.37,17.95 8.22,17.36C8.08,16.78 7.63,16.32 7.06,16.15C6.48,15.99 5.86,16.14 5.43,16.56" +
            "C4.99,16.98 4.82,17.59 4.96,18.18Z",
        "M11.95,16.43C12.17,17.33 13.09,17.88 13.99,17.66C14.89,17.43 15.43,16.52 15.21,15.62" +
            "C14.99,14.72 14.07,14.17 13.17,14.4C12.27,14.62 11.73,15.53 11.95,16.43Z",
        "M4.68,13.71L13.99,11.39",
        "M8.38,9.41L9.18,12.59",
        "M2.5,20.25L21.25,20.25",
        "M16.75,17.82L20.6,16.86",
        "M21.02,20.25C21.02,19.11 20.88,17.97 20.6,16.86",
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
        "M4.5,8L19.5,8C20.33,8 21,8.67 21,9.5L21,17.5C21,18.33 20.33,19 19.5,19L4.5,19C3.67,19 3,18.33 3,17.5" +
            "L3,9.5C3,8.67 3.67,8 4.5,8Z",
        "M6.5,8L6.5,6L9,6L9,8",
        "M15,8L15,6L17.5,6L17.5,8",
        "M5.5,13.5L8,13.5",
        "M6.75,12.25L6.75,14.75",
        "M16,13.5L18.5,13.5",
        "M12.6,10.5L10.9,13.75L13.1,13.75L11.4,17",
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
