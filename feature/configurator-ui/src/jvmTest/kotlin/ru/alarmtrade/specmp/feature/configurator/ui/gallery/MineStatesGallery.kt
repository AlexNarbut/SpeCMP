package ru.alarmtrade.specmp.feature.configurator.ui.gallery

import java.io.File
import kotlin.test.Test
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.view.dialog.CmpSnackbarHostState
import ru.alarmtrade.specmp.feature.configurator.domain.model.LocalConfiguration
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ConfiguratorError
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine.MineActions
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine.MineScreen
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine.MineState
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.mine.withLists

/**
 * Состояния «Моих конфигураций» без эмулятора (телефон 412×915, альбом 800×360 — одна панель, desktop 1280×800) — PNG
 * светлой и тёмной темы в `build/state-gallery/configurator-mine/`:
 * `./gradlew :feature:configurator-ui:jvmTest --tests '*Gallery*'`.
 */
class MineStatesGallery {

    private val out = File("build/state-gallery/configurator-mine")

    private val catalog = listOf(DeviceModel("DX-9X", "Pro (DX-9X)"), DeviceModel("DX-4GS", "DX-4GS"))

    private val items = listOf(
        item(1, "Kia Sportage — автозапуск", "Автозапуск по температуре, турботаймер", "DX-9X", day = 21),
        item(2, "Lada Vesta базовая", "", "DX-4GS", day = 18),
        item(3, "Camry 70 — штатный ключ", "Обход иммобилайзера, CAN", "DX-9X", day = 12),
        item(4, "Haval Jolion", "Поворотники при постановке", "DX-9X", day = 3),
    )

    private val base = MineState(catalog = catalog)

    private val timeout = base.copy(list = LCEState.Error(ConfiguratorError.Common(ApiError.Timeout)))

    @Test
    fun `01 loading`() = render("01-loading", base)

    @Test
    fun `02 read error with reason`() = render("02-error-reason", timeout)

    @Test
    fun `03 read error without reason`() =
        render("03-error-plain", base.copy(list = LCEState.Error(ConfiguratorError.LoadFailed)))

    @Test
    fun `04 error while retrying`() = render(
        "04-error-retrying",
        base.copy(list = LCEState.Error(ConfiguratorError.LoadFailed)),
        then = base,
    )

    @Test
    fun `05 empty`() = render("05-empty", content(emptyList()))

    @Test
    fun `06 empty pick mode with filter`() = render(
        "06-empty-pick-filter",
        content(items.filter { it.deviceName == "DX-9X" }, pickMode = true, modelFilter = "DX-4GS"),
    )

    @Test
    fun `07 empty pick mode without filter`() = render("07-empty-pick-plain", content(emptyList(), pickMode = true))

    @Test
    fun `08 nothing found by search`() = render("08-not-found", content(items, query = "Mazda"))

    @Test
    fun `09 list`() = render("09-list", content(items))

    @Test
    fun `10 wide, nothing selected`() = render("10-wide-detail-empty", content(items), size = GalleryWide)

    @Test
    fun `11 landscape loading`() = render("11-land-loading", base, size = GalleryLand)

    @Test
    fun `12 landscape error`() = render("12-land-error", timeout, size = GalleryLand)

    @Test
    fun `12b landscape error, search scrolled away`() =
        render("12b-land-error-scrolled", timeout, size = GalleryLand, scroll = scrollAway)

    @Test
    fun `13 landscape empty`() = render("13-land-empty", content(emptyList()), size = GalleryLand)

    @Test
    fun `13b landscape empty, scrolled to the end`() =
        render("13b-land-empty-scrolled", content(emptyList()), size = GalleryLand, scroll = scrollAway)

    @Test
    fun `14 landscape nothing found`() =
        render("14-land-not-found", content(items, query = "Mazda"), size = GalleryLand)

    @Test
    fun `15 landscape list, single pane`() = render("15-land-list", content(items), size = GalleryLand)

    @Test
    fun `16 desktop loading`() = render("16-desk-loading", base, size = GalleryDesk)

    @Test
    fun `17 desktop error`() = render("17-desk-error", timeout, size = GalleryDesk)

    @Test
    fun `18 desktop empty`() = render("18-desk-empty", content(emptyList()), size = GalleryDesk)

    @Test
    fun `19 desktop nothing found`() = render("19-desk-not-found", content(items, query = "Mazda"), size = GalleryDesk)

    @Test
    fun `20 desktop nothing selected`() = render("20-desk-detail-empty", content(items), size = GalleryDesk)

    private val scrollAway = 20f

    private fun content(
        list: List<LocalConfiguration>,
        pickMode: Boolean = false,
        modelFilter: String? = null,
        query: String = "",
    ) = base.copy(list = LCEState.Content(list), pickMode = pickMode, modelFilter = modelFilter, query = query)
        .withLists()

    private fun render(
        name: String,
        state: MineState,
        then: MineState? = null,
        size: Pair<Int, Int> = GalleryPhone,
        scroll: Float = 0f,
    ) = renderGalleryFrame(out, name, state, size, then, scroll) { MineScreen(it, actions, CmpSnackbarHostState()) }

    private fun item(id: Long, name: String, description: String, deviceName: String, day: Int) = LocalConfiguration(
        id = id,
        name = name,
        description = description,
        deviceName = deviceName,
        created = LocalDateTime(2026, 11, day, 10, 0),
        updated = LocalDateTime(2026, 12, day, 14, 20),
    )

    private val actions = MineActions(
        onBack = {},
        onOpen = {},
        onSelect = {},
        onQueryChange = {},
        onModelFilter = {},
        onResetFilter = {},
        onLoadMore = {},
        onRetry = {},
        onMenu = {},
        onCreateRequest = {},
        onCreateScratch = {},
        onCreateCloud = {},
        onCreateFile = {},
        onRenameRequest = {},
        onRenameChange = { _, _ -> },
        onRenameSubmit = {},
        onCopy = { _, _ -> },
        onExport = {},
        onWrite = {},
        onDeleteRequest = {},
        onDeleteConfirm = {},
        onDialogDismiss = {},
        onListWidthChange = {},
        onCreateFromUnit = {},
        onViewUnit = {},
        onUnitCancel = {},
        onUnitRetry = {},
        onUnitFormChange = { _, _ -> },
        onUnitFormSubmit = {},
        onReplaceRequest = {},
        onReplaceConfirm = {},
    )
}
