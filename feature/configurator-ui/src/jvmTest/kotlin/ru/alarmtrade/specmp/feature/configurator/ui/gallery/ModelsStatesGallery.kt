package ru.alarmtrade.specmp.feature.configurator.ui.gallery

import java.io.File
import kotlin.test.Test
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.models.ModelsScreen
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.models.ModelsState

/**
 * Выбор модели блока без эмулятора (телефон 412×915, desktop 1280×800) — PNG светлой и тёмной темы в
 * `build/state-gallery/configurator-models/`: `./gradlew :feature:configurator-ui:jvmTest --tests '*Gallery*'`.
 */
class ModelsStatesGallery {

    private val out = File("build/state-gallery/configurator-models")

    private val models = listOf(
        DeviceModel("DX-9X", "Pro (DX-9X)"),
        DeviceModel("DX-4GS", "DX-4GS"),
        DeviceModel("DX-6X", "DX-6X"),
        DeviceModel("DXL-4970", "DXL-4970"),
        DeviceModel("VX-4G", "VX-4G"),
    )

    private val base = ModelsState(list = LCEState.Loading)

    private val error = base.copy(list = LCEState.Error(ConfiguratorError.Common(ApiError.NoConnection)))

    private val list = base.copy(
        list = LCEState.Content(models),
        recent = listOf(models[1]),
        connected = models.first(),
    )

    @Test
    fun `01 phone loading`() = render("01-phone-loading", base, GalleryPhone)

    @Test
    fun `02 phone error with reason`() = render("02-phone-error", error, GalleryPhone)

    @Test
    fun `03 phone error without reason`() =
        render("03-phone-error-plain", base.copy(list = LCEState.Error(ConfiguratorError.LoadFailed)), GalleryPhone)

    @Test
    fun `04 phone error while retrying`() = render("04-phone-error-retrying", error, GalleryPhone, then = base)

    @Test
    fun `05 phone list`() = render("05-phone-list", list, GalleryPhone)

    @Test
    fun `06 phone nothing found`() = render("06-phone-not-found", list.copy(query = "Омега"), GalleryPhone)

    @Test
    fun `07 phone nothing found, recent matches`() = render(
        "07-phone-not-found-recent",
        list.copy(recent = listOf(DeviceModel("DX-1", "Омега-1")), query = "Омега"),
        GalleryPhone,
    )

    @Test
    fun `21 desktop loading`() = render("21-desk-loading", base, GalleryDesk)

    @Test
    fun `22 desktop error`() = render("22-desk-error", error, GalleryDesk)

    @Test
    fun `23 desktop error while retrying`() = render("23-desk-error-retrying", error, GalleryDesk, then = base)

    @Test
    fun `25 desktop list`() = render("25-desk-list", list, GalleryDesk)

    @Test
    fun `26 desktop nothing found`() = render("26-desk-not-found", list.copy(query = "Омега"), GalleryDesk)

    private fun render(name: String, state: ModelsState, size: Pair<Int, Int>, then: ModelsState? = null) =
        renderGalleryFrame(out, name, state, size, then) {
            ModelsScreen(
                state = it,
                onBack = {},
                onQueryChange = {},
                onPick = {},
                onRecentRemove = {},
                onRetry = {},
                onDialogDismiss = {},
            )
        }
}
