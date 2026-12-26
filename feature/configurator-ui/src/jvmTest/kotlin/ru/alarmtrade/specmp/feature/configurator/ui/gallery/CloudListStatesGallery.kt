package ru.alarmtrade.specmp.feature.configurator.ui.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationSummary
import ru.alarmtrade.specmp.feature.configurator.domain.model.ConfigurationCar
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud.CloudListScreen
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud.CloudListState
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud.withLists

/**
 * Список «Из облака» без эмулятора (телефон 412×915, альбом 800×360 — одна панель, desktop 1280×800) — PNG светлой
 * и тёмной темы в `build/state-gallery/configurator-cloud/`: `./gradlew :feature:configurator-ui:jvmTest --tests '*Gallery*'`.
 */
class CloudListStatesGallery {

    private val out = File("build/state-gallery/configurator-cloud")

    private val catalog = listOf(DeviceModel("DX-9X", "Pro (DX-9X)"), DeviceModel("DX-4GS", "DX-4GS"))

    private val car = ConfigurationCar(1, "Kia", "Sportage", "2022")

    private val items = listOf(
        item(1, "Автозапуск по температуре", "Турботаймер, прогрев до +20", "DX-9X", rating = 5),
        item(2, "Штатный ключ без обходчика", "CAN, обход иммобилайзера", "DX-9X", rating = 4),
        item(3, "Базовая охрана", "", "DX-4GS", rating = null),
        item(4, "Поворотники при постановке", "Подтверждение светом и звуком", "DX-9X", rating = 3),
    )

    private val base = CloudListState(catalog = catalog)

    private val error = base.copy(list = LCEState.Error(ConfiguratorError.Common(ApiError.NoConnection))).withLists()

    private val empty = base.copy(list = LCEState.Content(emptyList())).withLists()

    private val notFound = base.copy(
        list = LCEState.Content(items.filter { it.deviceName == "DX-9X" }),
        modelFilter = "DX-4GS",
    ).withLists()

    private val list = base.copy(list = LCEState.Content(items)).withLists()

    @Test
    fun `01 phone loading`() = render("01-phone-loading", base, GalleryPhone)

    @Test
    fun `02 phone error`() = render("02-phone-error", error, GalleryPhone)

    @Test
    fun `02b phone error without reason`() = render(
        "02b-phone-error-plain",
        base.copy(list = LCEState.Error(ConfiguratorError.LoadFailed)).withLists(),
        GalleryPhone,
    )

    @Test
    fun `03 phone error while retrying`() = render("03-phone-error-retrying", error, GalleryPhone, then = base)

    @Test
    fun `04 phone empty`() = render("04-phone-empty", empty, GalleryPhone)

    @Test
    fun `05 phone nothing found by model filter`() = render("05-phone-not-found", notFound, GalleryPhone)

    @Test
    fun `06 phone list`() = render("06-phone-list", list, GalleryPhone)

    @Test
    fun `11 landscape loading`() = render("11-land-loading", base, GalleryLand)

    @Test
    fun `12 landscape error`() = render("12-land-error", error, GalleryLand)

    @Test
    fun `12b landscape error, filters scrolled away`() =
        render("12b-land-error-scrolled", error, GalleryLand, scroll = scrollAway)

    @Test
    fun `13 landscape error while retrying`() = render("13-land-error-retrying", error, GalleryLand, then = base)

    @Test
    fun `14 landscape empty`() = render("14-land-empty", empty, GalleryLand)

    @Test
    fun `14b landscape empty, filters scrolled away`() =
        render("14b-land-empty-scrolled", empty, GalleryLand, scroll = scrollAway)

    @Test
    fun `15 landscape nothing found`() = render("15-land-not-found", notFound, GalleryLand)

    @Test
    fun `16 landscape list, single pane`() = render("16-land-list", list, GalleryLand)

    @Test
    fun `16b landscape list scrolled`() = render("16b-land-list-scrolled", list, GalleryLand, scroll = scrollAway)

    @Test
    fun `21 desktop loading`() = render("21-desk-loading", base, GalleryDesk)

    @Test
    fun `22 desktop error`() = render("22-desk-error", error, GalleryDesk)

    @Test
    fun `23 desktop error while retrying`() = render("23-desk-error-retrying", error, GalleryDesk, then = base)

    @Test
    fun `24 desktop empty`() = render("24-desk-empty", empty, GalleryDesk)

    @Test
    fun `25 desktop nothing found`() = render("25-desk-not-found", notFound, GalleryDesk)

    @Test
    fun `26 desktop list, item selected`() = render("26-desk-list", list.copy(selectedId = 1), GalleryDesk)

    @Test
    fun `27 desktop list, nothing selected`() = render("27-desk-detail-empty", list, GalleryDesk)

    private val scrollAway = 20f

    private fun render(
        name: String,
        state: CloudListState,
        size: Pair<Int, Int>,
        then: CloudListState? = null,
        scroll: Float = 0f,
    ) = renderGalleryFrame(out, name, state, size, then, scroll) {
        CloudListScreen(
            state = it,
            carTitle = car.title,
            onBack = {},
            onOrder = {},
            onModelFilter = {},
            onRetry = {},
            onOpen = {},
            onSelect = {},
            onListWidthChange = {},
            snackbarHostState = CmpSnackbarHostState(),
            detail = {},
        )
    }

    private fun item(id: Int, name: String, description: String, deviceName: String, rating: Int?) =
        CloudConfigurationSummary(
            id = id,
            name = name,
            shortDescription = description,
            deviceName = deviceName,
            deviceTitle = deviceName,
            car = car,
            author = "Мастер $id",
            rating = rating,
            updated = LocalDateTime(2026, 12, 20 - id, 14, 20),
            onlyForAuthor = false,
        )
}
