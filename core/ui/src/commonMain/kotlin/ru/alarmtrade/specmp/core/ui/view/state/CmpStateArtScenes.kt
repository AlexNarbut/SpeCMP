// Сгенерировано scripts/state-art/state_art.py — не править вручную.

package ru.alarmtrade.specmp.core.ui.view.state

import androidx.compose.ui.graphics.Color
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpColors
import ru.alarmtrade.specmp.core.ui.theme.tokens.CmpSpacing

enum class CmpStateScene { ErrorRemote, ErrorLocal, NotFound, Empty }

internal enum class StateArtRole { Floor, Body, BodyShade, Paper, Accent, AccentLine }

internal enum class StateArtAnim { Sway, Settle, Rise }

internal const val STATE_ART_WIDTH: Float = 112f
internal const val STATE_ART_HEIGHT: Float = 84f

internal fun StateArtAnim.motion(): StateArtMotion = when (this) {
    StateArtAnim.Sway -> StateArtMotion(degrees = -10f, pivotX = 0f, pivotY = 0.5f)
    StateArtAnim.Settle -> StateArtMotion(degrees = 9f, pivotX = 0.5f, pivotY = 1f)
    StateArtAnim.Rise -> StateArtMotion(offsetY = CmpSpacing.space4.value, fade = true)
}

internal fun CmpColors.stateArtColor(role: StateArtRole, dark: Boolean): Color = when (role) {
    StateArtRole.Floor -> if (dark) {
        artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 12)
    } else {
        artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 10)
    }

    StateArtRole.Body -> artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 32)

    StateArtRole.BodyShade -> artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 52)

    StateArtRole.Paper -> if (dark) {
        artMix(foregroundOnDarkPrimaryDefault, backgroundPagePrimary, percent = 6)
    } else {
        artToken(backgroundSurfaceCard)
    }

    StateArtRole.Accent -> if (dark) {
        artMix(brandPrimaryDefault, foregroundOnDarkPrimaryDefault, percent = 85)
    } else {
        artMix(brandPrimaryDefault, backgroundPagePrimary, percent = 40)
    }

    StateArtRole.AccentLine -> if (dark) {
        artMix(brandPrimaryDefault, foregroundOnDarkPrimaryDefault, percent = 60)
    } else {
        artToken(brandPrimaryDefault)
    }
}

internal fun CmpStateScene.artElements(): List<StateArtElement> = when (this) {
    CmpStateScene.ErrorRemote -> ErrorRemoteArt
    CmpStateScene.ErrorLocal -> ErrorLocalArt
    CmpStateScene.NotFound -> NotFoundArt
    CmpStateScene.Empty -> EmptyArt
}

private val ErrorRemoteArt: List<StateArtElement> by lazy {
    listOf(
        StateArtElement(
            "M10.5 76H101.5A2.5 2.5 0 0 1 104 78.5V78.5A2.5 2.5 0 0 1 101.5 81H10.5" +
                "A2.5 2.5 0 0 1 8 78.5V78.5A2.5 2.5 0 0 1 10.5 76Z",
            StateArtRole.Floor,
        ),
        StateArtElement(
            "M11 70H63A3 3 0 0 1 66 73V73A3 3 0 0 1 63 76H11A3 3 0 0 1 8 73V73A3 3 0 0 1 11 70Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M16 28H56A6 6 0 0 1 62 34V66A6 6 0 0 1 56 72H16A6 6 0 0 1 10 66V34A6 6 0 0 1 16 28Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M18.5 35H35.5A2.5 2.5 0 0 1 38 37.5V45.5A2.5 2.5 0 0 1 35.5 48H18.5A2.5 2.5 0 0 1 16 45.5" +
                "V37.5A2.5 2.5 0 0 1 18.5 35Z",
            StateArtRole.Paper,
        ),
        StateArtElement(
            "M20 41.5L22.5 41.5M24.5 41.5L27 41.5M29 41.5L31.5 41.5M33.5 41.5L34 41.5",
            StateArtRole.BodyShade,
            stroke = 1.5f,
        ),
        StateArtElement(
            "M16 58H38M16 63H38",
            StateArtRole.BodyShade,
            stroke = 1.5f,
        ),
        StateArtElement(
            "M47 36H53A3 3 0 0 1 56 39V55A3 3 0 0 1 53 58H47A3 3 0 0 1 44 55V39A3 3 0 0 1 47 36Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M47.5 41V53M50 41V53M52.5 41V53",
            StateArtRole.Body,
            stroke = 1.5f,
        ),
        StateArtElement(
            "M79.5 36H86.5A3.5 3.5 0 0 1 90 39.5V48.5A3.5 3.5 0 0 1 86.5 52H79.5A3.5 3.5 0 0 1 76 48.5" +
                "V39.5A3.5 3.5 0 0 1 79.5 36Z",
            StateArtRole.BodyShade,
            anim = StateArtAnim.Rise,
        ),
        StateArtElement(
            "M70 40.5H76M70 44H76M70 47.5H76",
            StateArtRole.BodyShade,
            stroke = 1.5f,
            anim = StateArtAnim.Rise,
        ),
        StateArtElement(
            "M81 36C81 24 90 16 96 4M85 36C85 26 96 18 104 4",
            StateArtRole.BodyShade,
            stroke = 2f,
            anim = StateArtAnim.Rise,
        ),
    )
}

private val ErrorLocalArt: List<StateArtElement> by lazy {
    listOf(
        StateArtElement(
            "M10.5 76H101.5A2.5 2.5 0 0 1 104 78.5V78.5A2.5 2.5 0 0 1 101.5 81H10.5" +
                "A2.5 2.5 0 0 1 8 78.5V78.5A2.5 2.5 0 0 1 10.5 76Z",
            StateArtRole.Floor,
        ),
        StateArtElement(
            "M9 70H53A3 3 0 0 1 56 73V73A3 3 0 0 1 53 76H9A3 3 0 0 1 6 73V73A3 3 0 0 1 9 70Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M14 26H46A6 6 0 0 1 52 32V66A6 6 0 0 1 46 72H14A6 6 0 0 1 8 66V32A6 6 0 0 1 14 26Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M16.5 32H43.5A2.5 2.5 0 0 1 46 34.5V39.5A2.5 2.5 0 0 1 43.5 42H16.5A2.5 2.5 0 0 1 14 39.5" +
                "V34.5A2.5 2.5 0 0 1 16.5 32Z",
            StateArtRole.Paper,
        ),
        StateArtElement(
            "M16 48H20A2 2 0 0 1 22 50V60A2 2 0 0 1 20 62H16A2 2 0 0 1 14 60V50A2 2 0 0 1 16 48ZM28 48" +
                "H32A2 2 0 0 1 34 50V60A2 2 0 0 1 32 62H28A2 2 0 0 1 26 60V50A2 2 0 0 1 28 48ZM40 48H44" +
                "A2 2 0 0 1 46 50V60A2 2 0 0 1 44 62H40A2 2 0 0 1 38 60V50A2 2 0 0 1 40 48Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M63 56H68A3 3 0 0 1 71 59V64A3 3 0 0 1 68 67H63A3 3 0 0 1 60 64V59A3 3 0 0 1 63 56Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M63 67V76M68 67V76",
            StateArtRole.BodyShade,
            stroke = 2f,
        ),
        StateArtElement(
            "M80.14 57.41L84.55 59.76A3 3 0 0 1 85.8 63.82L83.92 67.35A3 3 0 0 1 79.86 68.59" +
                "L75.45 66.24A3 3 0 0 1 74.2 62.18L76.08 58.65A3 3 0 0 1 80.14 57.41Z",
            StateArtRole.BodyShade,
            anim = StateArtAnim.Settle,
        ),
        StateArtElement(
            "M75.45 66.24L72.16 72.42M79.86 68.59L76.57 74.77",
            StateArtRole.BodyShade,
            stroke = 2f,
        ),
        StateArtElement(
            "M101.5 70.5H106.5A1.5 1.5 0 0 1 108 72V72A1.5 1.5 0 0 1 106.5 73.5H101.5" +
                "A1.5 1.5 0 0 1 100 72V72A1.5 1.5 0 0 1 101.5 70.5Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M93 72A4 4 0 1 1 101 72A4 4 0 1 1 93 72Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M95.5 72A1.5 1.5 0 1 1 98.5 72A1.5 1.5 0 1 1 95.5 72Z",
            StateArtRole.Paper,
        ),
    )
}

private val NotFoundArt: List<StateArtElement> by lazy {
    listOf(
        StateArtElement(
            "M10.5 76H101.5A2.5 2.5 0 0 1 104 78.5V78.5A2.5 2.5 0 0 1 101.5 81H10.5" +
                "A2.5 2.5 0 0 1 8 78.5V78.5A2.5 2.5 0 0 1 10.5 76Z",
            StateArtRole.Floor,
        ),
        StateArtElement(
            "M25 14H87A5 5 0 0 1 92 19V49A5 5 0 0 1 87 54H25A5 5 0 0 1 20 49V19A5 5 0 0 1 25 14Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M28 19H84A3 3 0 0 1 87 22V46A3 3 0 0 1 84 49H28A3 3 0 0 1 25 46V22A3 3 0 0 1 28 19Z",
            StateArtRole.Paper,
        ),
        StateArtElement(
            "M42.13 35.49L64.48 28.23A2.25 2.25 0 0 1 67.31 29.67L67.31 29.67" +
                "A2.25 2.25 0 0 1 65.87 32.51L43.52 39.77A2.25 2.25 0 0 1 40.69 38.33L40.69 38.33" +
                "A2.25 2.25 0 0 1 42.13 35.49ZM36.2 38.3A4.5 4.5 0 1 1 45.2 38.3A4.5 4.5 0 1 1 36.2 38.3Z" +
                "M62.8 29.7A4.5 4.5 0 1 1 71.8 29.7A4.5 4.5 0 1 1 62.8 29.7Z",
            StateArtRole.Accent,
        ),
        StateArtElement(
            "M32 24H42A2 2 0 0 1 44 26V26A2 2 0 0 1 42 28H32A2 2 0 0 1 30 26V26A2 2 0 0 1 32 24ZM72 41" +
                "H80A2 2 0 0 1 82 43V43A2 2 0 0 1 80 45H72A2 2 0 0 1 70 43V43A2 2 0 0 1 72 41Z",
            StateArtRole.Floor,
        ),
        StateArtElement(
            "M19 52H93A3 3 0 0 1 96 55V55A3 3 0 0 1 93 58H19A3 3 0 0 1 16 55V55A3 3 0 0 1 19 52Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M23 56H89A5 5 0 0 1 94 61V71A5 5 0 0 1 89 76H23A5 5 0 0 1 18 71V61A5 5 0 0 1 23 56Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M48.5 63H63.5A2.5 2.5 0 0 1 66 65.5V65.5A2.5 2.5 0 0 1 63.5 68H48.5A2.5 2.5 0 0 1 46 65.5" +
                "V65.5A2.5 2.5 0 0 1 48.5 63Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M27.5 58H30.5A1.5 1.5 0 0 1 32 59.5V62.5A1.5 1.5 0 0 1 30.5 64H27.5A1.5 1.5 0 0 1 26 62.5" +
                "V59.5A1.5 1.5 0 0 1 27.5 58ZM81.5 58H84.5A1.5 1.5 0 0 1 86 59.5V62.5A1.5 1.5 0 0 1 84.5 64" +
                "H81.5A1.5 1.5 0 0 1 80 62.5V59.5A1.5 1.5 0 0 1 81.5 58Z",
            StateArtRole.BodyShade,
        ),
    )
}

private val EmptyArt: List<StateArtElement> by lazy {
    listOf(
        StateArtElement(
            "M10.5 76H101.5A2.5 2.5 0 0 1 104 78.5V78.5A2.5 2.5 0 0 1 101.5 81H10.5" +
                "A2.5 2.5 0 0 1 8 78.5V78.5A2.5 2.5 0 0 1 10.5 76Z",
            StateArtRole.Floor,
        ),
        StateArtElement(
            "M33 14H71A5 5 0 0 1 76 19V71A5 5 0 0 1 71 76H33A5 5 0 0 1 28 71V19A5 5 0 0 1 33 14Z",
            StateArtRole.Body,
        ),
        StateArtElement(
            "M46 9H58A3 3 0 0 1 61 12V15A3 3 0 0 1 58 18H46A3 3 0 0 1 43 15V12A3 3 0 0 1 46 9Z",
            StateArtRole.BodyShade,
        ),
        StateArtElement(
            "M35 21H69A2 2 0 0 1 71 23V69A2 2 0 0 1 69 71H35A2 2 0 0 1 33 69V23A2 2 0 0 1 35 21Z",
            StateArtRole.Paper,
        ),
        StateArtElement(
            "M37 25H67V67H37Z",
            StateArtRole.BodyShade,
            stroke = 1.5f,
        ),
        StateArtElement(
            "M53 60H67M53 60V67M53 63.5H67",
            StateArtRole.BodyShade,
            stroke = 1.5f,
        ),
        StateArtElement(
            "M83 70H97A3 3 0 0 1 100 73V73A3 3 0 0 1 97 76H83A3 3 0 0 1 80 73V73A3 3 0 0 1 83 70Z",
            StateArtRole.Accent,
            anim = StateArtAnim.Rise,
        ),
        StateArtElement(
            "M99 70.75L105 73L99 75.25Z",
            StateArtRole.AccentLine,
            anim = StateArtAnim.Rise,
        ),
    )
}
