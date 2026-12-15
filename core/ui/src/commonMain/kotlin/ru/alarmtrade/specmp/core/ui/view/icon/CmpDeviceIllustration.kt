package ru.alarmtrade.specmp.core.ui.view.icon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import ru.alarmtrade.specmp.core.ui.theme.CmpTheme

@Composable
fun CmpDeviceIllustration(art: CmpDeviceArt, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val colors = CmpTheme.colors
    val layers = art.layers()
    Box(modifier = modifier) {
        CmpIcon(layers.fill, contentDescription, Modifier.fillMaxSize(), tint = colors.brandPrimaryHighlight)
        CmpIcon(layers.mid, null, Modifier.fillMaxSize(), tint = colors.brandPrimaryDisabled)
        CmpIcon(layers.line, null, Modifier.fillMaxSize(), tint = colors.brandPrimaryDefault)
        CmpIcon(layers.detail, null, Modifier.fillMaxSize(), tint = colors.foregroundOnDarkSecondaryDefault)
    }
}

private class ArtLayers(val fill: ImageVector, val mid: ImageVector, val line: ImageVector, val detail: ImageVector)

private fun CmpDeviceArt.layers(): ArtLayers = when (this) {
    CmpDeviceArt.AlarmUnit -> AlarmUnitArt
    CmpDeviceArt.Immobilizer -> ImmobilizerArt
}

private const val ART_LINE = 0.75f

private val AlarmUnitArt: ArtLayers by lazy {
    ArtLayers(
        fill = fillLayer("AlarmUnitArtFill", ALARM_UNIT_BODY),
        mid = fillLayer(
            "AlarmUnitArtMid",
            "M3.3,16.5H20.7C20.7,17.4 20.6,18.3 20.5,19.1Q20.3,20.1 19.4,20.1H15.3L14.55,18.3H9.45L8.7,20.1H4.6" +
                "Q3.7,20.1 3.5,19.1C3.4,18.3 3.3,17.4 3.3,16.5Z",
            "M10.28,6.59L11,4.1Q12,3.8 13,4.1L13.72,6.59C13.5,7.6 12.8,8.9 12,8.9C11.2,8.9 10.5,7.6 10.28,6.59Z",
        ),
        line = strokeLayer("AlarmUnitArtLine", ART_LINE, ALARM_UNIT_BODY, ALARM_UNIT_BAND, ALARM_UNIT_SKIRT),
        detail = strokeLayer("AlarmUnitArtDetail", ART_LINE, "M10.2,18.3V20.6H13.8V18.3", "M5.5,10H8"),
    )
}

private val ImmobilizerArt: ArtLayers by lazy {
    ArtLayers(
        fill = fillLayer("ImmobilizerArtFill", IMMOBILIZER_BODY),
        mid = fillLayer("ImmobilizerArtMid", "M7.8,4.2Q8.5,4.07 9.2,3.97V14.6Q9.2,15.8 7.8,16Z"),
        line = strokeLayer("ImmobilizerArtLine", ART_LINE, IMMOBILIZER_BODY, IMMOBILIZER_EDGE, IMMOBILIZER_LIP),
        detail = strokeLayer(
            "ImmobilizerArtDetail",
            ART_LINE,
            "M10.25,3.95V5.4Q10.6,5.85 10.95,5.4V3.85",
            "M13.05,3.85V5.4Q13.4,5.85 13.75,5.4V3.95",
        ),
    )
}
