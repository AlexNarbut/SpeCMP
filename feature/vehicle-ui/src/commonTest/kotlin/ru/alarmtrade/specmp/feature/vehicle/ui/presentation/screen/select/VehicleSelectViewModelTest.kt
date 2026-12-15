package ru.alarmtrade.specmp.feature.vehicle.ui.presentation.screen.select

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.FakePaneWidthStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.core.ui.lce.content
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarBrand
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCapability
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarCard
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarFeature
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarFeatureGroup
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarModel
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarSummary
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CarTrim
import ru.alarmtrade.specmp.feature.vehicle.domain.model.CatalogQuery
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleCatalog
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceFilter
import ru.alarmtrade.specmp.feature.vehicle.domain.model.VehicleDeviceType
import ru.alarmtrade.specmp.feature.vehicle.domain.repository.RecentVehiclesRepository
import ru.alarmtrade.specmp.feature.vehicle.domain.repository.VehicleCatalogRepository
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.model.CatalogError
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectMode
import ru.alarmtrade.specmp.feature.vehicle.ui.presentation.navigation.VehicleSelectRequest

class VehicleSelectViewModelTest {

    // Unconfined: значение state доходит сразу после интента (без runCurrent в каждом шаге).
    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeCatalog()
    private val recent = FakeRecent()
    private val viewModels = mutableListOf<VehicleSelectViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun test(block: suspend TestScope.() -> Unit): TestResult = runTest(dispatcher) {
        try {
            block()
        } finally {
            viewModels.forEach { it.viewModelScope.cancel() }
        }
    }

    private fun TestScope.viewModel(
        mode: VehicleSelectMode = VehicleSelectMode.VIEW,
        catalog: VehicleCatalog = VehicleCatalog.ALL,
        device: VehicleDeviceFilter? = VehicleDeviceFilter.Device("DX-9X"),
        firmwareCanCode: String? = null,
        warnOnCanMismatch: Boolean = false,
    ): Pair<VehicleSelectViewModel, MutableList<VehicleSelectEffect>> {
        val vm = VehicleSelectViewModel(
            request = VehicleSelectRequest(mode, catalog, device, firmwareCanCode, warnOnCanMismatch),
            repository = repository,
            recentRepository = recent,
            paneWidths = FakePaneWidthStore(),
            dispatchers = testDispatchers(dispatcher),
            htmlBaseUrl = BASE_URL,
        ).also { viewModels += it }
        val effects = mutableListOf<VehicleSelectEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        // Как экран: state стартует работу по подписке (stateIn).
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        advanceUntilIdle()
        return vm to effects
    }

    private val VehicleSelectViewModel.s get() = state.value

    @Test
    fun `without device the type is chosen first and filters the catalog`() = test {
        val (vm, _) = viewModel(device = null)
        assertTrue(vm.s.showTypeChoice)
        assertEquals(0, repository.brandQueries.size)

        vm.onTypePick(VehicleDeviceType.MICROBOT)
        advanceUntilIdle()

        assertEquals(VehicleDeviceFilter.Type(VehicleDeviceType.MICROBOT), repository.brandQueries.last().device)
        assertEquals(FakeCatalog.brands, vm.s.brands.content)
    }

    @Test
    fun `brand loads models, model with one trim opens its card`() = test {
        val (vm, _) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        assertEquals(FakeCatalog.models, vm.s.models.content)

        vm.onModelPick(FakeCatalog.corolla, wide = false)
        advanceUntilIdle()

        assertEquals(FakeCatalog.corollaTrim.id, vm.s.selection.carId)
        assertIs<LCEState.Content<CarCard, CatalogError>>(vm.s.card)
        assertEquals(CardTab.FEATURES, vm.s.cardUi.tab)
        assertEquals(listOf<VehicleDeviceFilter?>(VehicleDeviceFilter.Device("DX-9X")), repository.cardDevices)
    }

    @Test
    fun `card of a chosen type asks for that type`() = test {
        val (vm, _) = viewModel(device = null)
        vm.onTypePick(VehicleDeviceType.MICROBOT)
        advanceUntilIdle()

        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()

        assertEquals(
            listOf<VehicleDeviceFilter?>(VehicleDeviceFilter.Type(VehicleDeviceType.MICROBOT)),
            repository.cardDevices,
        )
    }

    @Test
    fun `model with several trims shows them and back returns step by step`() = test {
        val (vm, effects) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        vm.onModelPick(FakeCatalog.camry, wide = false)
        advanceUntilIdle()
        assertEquals(FakeCatalog.camryTrims, vm.s.trims.content)
        assertNull(vm.s.selection.carId)

        vm.onTrimOpen(32)
        advanceUntilIdle()
        vm.onBack(VehicleLayout.COMPACT)
        assertNull(vm.s.selection.carId)
        assertEquals(FakeCatalog.camry, vm.s.selection.model)
        vm.onBack(VehicleLayout.COMPACT)
        assertNull(vm.s.selection.model)
        vm.onBack(VehicleLayout.COMPACT)
        assertNull(vm.s.selection.brand)
        vm.onBack(VehicleLayout.COMPACT)
        runCurrent()
        assertEquals(listOf<VehicleSelectEffect>(VehicleSelectEffect.Exit), effects)
    }

    @Test
    fun `back from a single-trim card on compact skips the trims step`() = test {
        val (vm, _) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        vm.onModelPick(FakeCatalog.corolla, wide = false)
        advanceUntilIdle()

        vm.onBack(VehicleLayout.COMPACT)

        assertNull(vm.s.selection.model)
        assertEquals(FakeCatalog.toyota, vm.s.selection.brand)
    }

    @Test
    fun `on wide window tapping the open model collapses it`() = test {
        val (vm, _) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        vm.onModelPick(FakeCatalog.camry, wide = true)
        advanceUntilIdle()

        vm.onModelPick(FakeCatalog.camry, wide = true)

        assertNull(vm.s.selection.model)
    }

    @Test
    fun `level error keeps the selection and retry reloads only that level`() = test {
        repository.failModels = true
        val (vm, _) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        assertEquals(LCEState.Error(CatalogError.LoadFailed), vm.s.models)
        assertEquals(FakeCatalog.toyota, vm.s.selection.brand)

        repository.failModels = false
        val brandLoads = repository.brandQueries.size
        vm.onRetry(CatalogLevel.MODELS)
        advanceUntilIdle()

        assertEquals(FakeCatalog.models, vm.s.models.content)
        assertEquals(brandLoads, repository.brandQueries.size)
    }

    @Test
    fun `a newer brand pick cancels the stale models load`() = test {
        val stale = CompletableDeferred<Unit>()
        repository.modelGates[FakeCatalog.toyota.id] = stale
        val (vm, _) = viewModel()
        vm.onBrandPick(FakeCatalog.toyota)
        advanceUntilIdle()
        assertEquals(LCEState.Loading, vm.s.models)

        vm.onBrandPick(FakeCatalog.kia)
        advanceUntilIdle()
        stale.complete(Unit)
        advanceUntilIdle()

        assertEquals(FakeCatalog.kia, vm.s.selection.brand)
        assertEquals(FakeCatalog.kiaModels, vm.s.models.content)
    }

    @Test
    fun `connection failure is kept as a network error`() = test {
        repository.failure = AppException(ApiError.NoConnection, IllegalStateException("offline"))
        repository.failBrands = true
        val (vm, _) = viewModel()
        assertEquals(LCEState.Error(CatalogError.Common(ApiError.NoConnection)), vm.s.brands)
    }

    @Test
    fun `filter draft is separate and apply reloads brands with groups`() = test {
        val (vm, _) = viewModel()
        vm.onFilterOpen()
        vm.onFilterToggle(CarFeatureGroup.TRAILER)
        vm.onFilterDismiss()
        assertTrue(vm.s.groups.isEmpty())

        vm.onFilterOpen()
        vm.onFilterToggle(CarFeatureGroup.TRAILER)
        vm.onFilterApply()
        advanceUntilIdle()

        assertEquals(setOf(CarFeatureGroup.TRAILER), vm.s.groups)
        assertEquals(setOf(CarFeatureGroup.TRAILER), repository.brandQueries.last().groups)
        assertNull(vm.s.filterDraft)

        vm.onFilterClear()
        advanceUntilIdle()
        assertTrue(repository.brandQueries.last().groups.isEmpty())
    }

    @Test
    fun `brand and model query loads the brand models`() = test {
        val (vm, _) = viewModel()
        vm.onQueryChange("toyota cam")
        advanceUntilIdle()

        assertEquals(ComboSearch(FakeCatalog.toyota, "cam"), vm.s.combo)
        assertEquals(FakeCatalog.models, vm.s.comboModels.content)

        vm.onModelPick(FakeCatalog.camry, wide = false)
        advanceUntilIdle()
        assertEquals(FakeCatalog.toyota, vm.s.selection.brand)
        assertEquals(FakeCatalog.camry, vm.s.selection.model)
        assertNull(vm.s.combo)
    }

    @Test
    fun `clearing the brand and model query drops the combo`() = test {
        val (vm, _) = viewModel()
        vm.onQueryChange("toyota cam")
        advanceUntilIdle()
        assertEquals(FakeCatalog.models, vm.s.comboModels.content)

        vm.onQueryChange("")

        assertEquals("", vm.s.query)
        assertNull(vm.s.combo)
        assertEquals(LCEState.None, vm.s.comboModels)
    }

    @Test
    fun `digits from the name search move to the CAN search`() = test {
        val (vm, _) = viewModel()
        vm.onSearchByCan("21549")
        advanceUntilIdle()

        assertEquals(SearchMode.CAN, vm.s.searchMode)
        assertEquals("2154", vm.s.canCode)
        assertEquals(listOf("2154"), repository.canQueries)
    }

    @Test
    fun `CAN search waits for 4 digits and opens a single result once`() = test {
        val (vm, _) = viewModel()
        vm.onSearchModeChange(SearchMode.CAN)
        vm.onCanCodeChange("215")
        advanceUntilIdle()
        assertTrue(repository.canQueries.isEmpty())

        vm.onCanCodeChange("2154")
        advanceUntilIdle()
        assertEquals(FakeCatalog.camrySummary.id, vm.s.selection.carId)

        vm.onBack(VehicleLayout.COMPACT)
        assertNull(vm.s.selection.carId)
        assertEquals(listOf(FakeCatalog.camrySummary), vm.s.canResults.content)

        vm.onCanCodeChange("1032")
        advanceUntilIdle()
        assertNull(vm.s.selection.carId)
        assertEquals(2, vm.s.canResults.content?.size)
    }

    @Test
    fun `device firmware CAN code is prefilled and searched in CAN mode`() = test {
        val (vm, _) = viewModel(firmwareCanCode = "2154")
        assertEquals("2154", vm.s.canCode)

        vm.onSearchModeChange(SearchMode.CAN)
        advanceUntilIdle()

        assertEquals(listOf("2154"), repository.canQueries)
    }

    @Test
    fun `pick from a trim row loads the summary and remembers the car`() = test {
        val (vm, effects) = viewModel(mode = VehicleSelectMode.PICK)
        vm.onPick(FakeCatalog.camrySummary.id)
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf<VehicleSelectEffect>(VehicleSelectEffect.Picked(FakeCatalog.camrySummary)), effects)
        assertEquals(listOf(FakeCatalog.camrySummary), recent.items(VehicleCatalog.ALL))
        assertEquals(listOf<VehicleDeviceFilter?>(VehicleDeviceFilter.Device("DX-9X")), repository.summaryDevices)
    }

    @Test
    fun `view mode ignores pick`() = test {
        val (vm, effects) = viewModel()
        vm.onPick(FakeCatalog.camrySummary.id)
        advanceUntilIdle()
        runCurrent()
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `CAN mismatch asks before picking`() = test {
        val (vm, effects) = viewModel(mode = VehicleSelectMode.PICK, firmwareCanCode = "9999", warnOnCanMismatch = true)
        vm.onPick(FakeCatalog.camrySummary.id)
        advanceUntilIdle()
        assertIs<VehicleDialog.CanMismatch>(vm.s.dialog)
        assertTrue(effects.isEmpty())

        vm.onMismatchConfirm()
        runCurrent()

        assertEquals(listOf<VehicleSelectEffect>(VehicleSelectEffect.Picked(FakeCatalog.camrySummary)), effects)
    }

    @Test
    fun `opening a card remembers it and recent opens from the top`() = test {
        val (vm, _) = viewModel()
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        assertEquals(listOf(FakeCatalog.camrySummary), vm.s.recent)

        vm.onBack(VehicleLayout.MEDIUM)
        assertEquals(CatalogSelection(), vm.s.selection)
    }

    @Test
    fun `removing a recent car drops it from the list`() = test {
        val (vm, _) = viewModel()
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()

        vm.onRecentRemove(FakeCatalog.camrySummary)
        advanceUntilIdle()

        assertEquals(emptyList(), vm.s.recent)
    }

    @Test
    fun `full description opens over the card with server base url and closes first on back`() = test {
        val (vm, effects) = viewModel()
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        assertEquals(BASE_URL, vm.s.htmlBaseUrl)

        vm.onHtmlOpen(HtmlSource.Note(0))
        runCurrent()
        assertEquals(HtmlSource.Note(0), vm.s.cardUi.htmlPage)

        vm.onBack(VehicleLayout.EXPANDED)
        runCurrent()

        assertNull(vm.s.cardUi.htmlPage)
        assertEquals(FakeCatalog.camrySummary.id, vm.s.selection.carId)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `full description from the capability note closes the note`() = test {
        val (vm, _) = viewModel()
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onCapabilityNote(CapabilityKind.ENGINE_BLOCK)
        runCurrent()
        assertIs<VehicleDialog.CapabilityNote>(vm.s.dialog)

        vm.onHtmlOpen(HtmlSource.Capability(CapabilityKind.ENGINE_BLOCK))
        runCurrent()

        assertNull(vm.s.dialog)
        assertEquals(HtmlSource.Capability(CapabilityKind.ENGINE_BLOCK), vm.s.cardUi.htmlPage)
    }

    @Test
    fun `full description needs a loaded card and closes on close`() = test {
        val (vm, _) = viewModel()
        vm.onHtmlOpen(HtmlSource.Note(0))
        runCurrent()
        assertNull(vm.s.cardUi.htmlPage)

        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onHtmlOpen(HtmlSource.Note(0))
        runCurrent()
        vm.onHtmlClose()
        runCurrent()
        assertNull(vm.s.cardUi.htmlPage)
    }

    @Test
    fun `pick details open over the summary and back returns to the summary on any width`() = test {
        val (vm, effects) = viewModel(mode = VehicleSelectMode.PICK)
        vm.onDetailsOpen()
        runCurrent()
        assertEquals(false, vm.s.cardUi.details)

        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onDetailsOpen()
        runCurrent()
        assertTrue(vm.s.cardUi.details)

        vm.onBack(VehicleLayout.EXPANDED)
        runCurrent()

        assertEquals(false, vm.s.cardUi.details)
        assertEquals(FakeCatalog.camrySummary.id, vm.s.selection.carId)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `pick details reset when another card opens`() = test {
        val (vm, _) = viewModel(mode = VehicleSelectMode.PICK)
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onDetailsOpen()
        runCurrent()

        vm.onCanResultOpen(FakeCatalog.camrySummary.copy(id = 41))
        advanceUntilIdle()

        assertEquals(false, vm.s.cardUi.details)
    }

    @Test
    fun `notes sheet opens only with notes, closes first on back and gives way to the full description`() = test {
        val (vm, _) = viewModel(mode = VehicleSelectMode.PICK)
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onNotesOpen()
        runCurrent()
        assertNull(vm.s.dialog)

        repository.notes = listOf("<p>Пин 6</p>", "<p>Схема</p><img src=\"/a.png\">")
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()
        vm.onNotesOpen()
        runCurrent()
        assertEquals(VehicleDialog.Notes, vm.s.dialog)

        vm.onBack(VehicleLayout.COMPACT)
        runCurrent()
        assertNull(vm.s.dialog)
        assertEquals(FakeCatalog.camrySummary.id, vm.s.selection.carId)

        vm.onNotesOpen()
        runCurrent()
        vm.onHtmlOpen(HtmlSource.Note(1))
        runCurrent()
        assertNull(vm.s.dialog)
        assertEquals(HtmlSource.Note(1), vm.s.cardUi.htmlPage)
    }

    @Test
    fun `on expanded window back with an open card leaves the screen`() = test {
        val (vm, effects) = viewModel()
        vm.onRecentOpen(FakeCatalog.camrySummary)
        advanceUntilIdle()

        vm.onBack(VehicleLayout.EXPANDED)
        runCurrent()

        assertEquals(listOf<VehicleSelectEffect>(VehicleSelectEffect.Exit), effects)
    }

    @Test
    fun `back from a chosen type returns to the type choice`() = test {
        val (vm, effects) = viewModel(device = null)
        vm.onTypePick(VehicleDeviceType.ALARM)
        advanceUntilIdle()

        vm.onBack(VehicleLayout.COMPACT)

        assertTrue(vm.s.showTypeChoice)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun `configurations catalog passes no groups`() = test {
        val (vm, _) = viewModel(catalog = VehicleCatalog.WITH_CONFIGURATIONS)
        assertTrue(!vm.s.mode.canSearchAvailable)
        vm.onFilterOpen()
        vm.onFilterToggle(CarFeatureGroup.MAIN)
        vm.onFilterApply()
        advanceUntilIdle()
        assertTrue(repository.brandQueries.last().groups.isEmpty())
        assertEquals(VehicleCatalog.WITH_CONFIGURATIONS, repository.brandQueries.last().catalog)
    }

    @Test
    fun `configurations catalog filters by the unit CAN code`() = test {
        viewModel(catalog = VehicleCatalog.WITH_CONFIGURATIONS, firmwareCanCode = "0370")
        advanceUntilIdle()

        assertEquals("0370", repository.brandQueries.last().canCode)
    }

    @Test
    fun `full catalog also filters by the unit CAN code`() = test {
        viewModel(catalog = VehicleCatalog.ALL, firmwareCanCode = "0370")
        advanceUntilIdle()

        assertEquals("0370", repository.brandQueries.last().canCode)
    }

    @Test
    fun `configurations catalog without a unit CAN code is not filtered`() = test {
        viewModel(catalog = VehicleCatalog.WITH_CONFIGURATIONS)
        advanceUntilIdle()

        assertEquals(null, repository.brandQueries.last().canCode)
    }
}

private class FakeCatalog : VehicleCatalogRepository {
    val brandQueries = mutableListOf<CatalogQuery>()
    val canQueries = mutableListOf<String>()
    val cardDevices = mutableListOf<VehicleDeviceFilter?>()
    val summaryDevices = mutableListOf<VehicleDeviceFilter?>()
    var failBrands = false
    var failModels = false
    var failure: Throwable = IllegalStateException("server")
    var notes: List<String> = emptyList()
    val modelGates = mutableMapOf<Int, CompletableDeferred<Unit>>()

    override suspend fun brands(query: CatalogQuery): Response<List<CarBrand>> {
        brandQueries += query
        return if (failBrands) error() else Response.Success(brands)
    }

    override suspend fun models(query: CatalogQuery, brandId: Int): Response<List<CarModel>> {
        modelGates[brandId]?.await()
        return if (failModels) error() else Response.Success(if (brandId == kia.id) kiaModels else models)
    }

    override suspend fun trims(query: CatalogQuery, modelId: Int): Response<List<CarTrim>> =
        Response.Success(if (modelId == camry.id) camryTrims else listOf(corollaTrim))

    override suspend fun card(
        carId: Int,
        device: VehicleDeviceFilter?,
        groups: Set<CarFeatureGroup>,
    ): Response<CarCard> {
        cardDevices += device
        return Response.Success(card(summaryOf(carId)).copy(notes = notes))
    }

    override suspend fun findByCanCode(
        canCode: String,
        device: VehicleDeviceFilter?,
        groups: Set<CarFeatureGroup>,
    ): Response<List<CarSummary>> {
        canQueries += canCode
        return Response.Success(
            when (canCode) {
                "2154" -> listOf(camrySummary)
                "1032" -> listOf(camrySummary.copy(id = 41), camrySummary.copy(id = 42))
                else -> emptyList()
            },
        )
    }

    override suspend fun summary(carId: Int, device: VehicleDeviceFilter?): Response<CarSummary> {
        summaryDevices += device
        return Response.Success(summaryOf(carId))
    }

    private fun summaryOf(carId: Int) = camrySummary.copy(id = carId)

    private fun error() = Response.Error(failure)

    companion object {
        val toyota = CarBrand(1, "Toyota", null)
        val kia = CarBrand(2, "Kia", null)
        val brands = listOf(kia, toyota)
        val kiaModels = listOf(CarModel(20, "Rio", null, 2015..2020))
        val camry = CarModel(10, "Camry", null, 2017..2023)
        val corolla = CarModel(11, "Corolla", null, 2018..2022)
        val models = listOf(camry, corolla)
        val camryTrims = listOf(CarTrim(31, "2.5 AT"), CarTrim(32, "3.5 AT"))
        val corollaTrim = CarTrim(35, "1.6 CVT")
        val camrySummary = CarSummary(31, "Toyota", "Camry", "2.5 AT", 2017..2023, "2154", null)

        fun card(summary: CarSummary) = CarCard(
            summary = summary,
            engineBlockByCan = CarCapability.Supported("<p>По CAN2</p><img src=\"/a.png\">"),
            keylessBypass = null,
            notes = emptyList(),
            features = listOf(
                CarFeature("Двери", null, CarFeatureGroup.MAIN, emptyList(), emptyList()),
            ),
            mountPoints = emptyList(),
            schemes = emptyList(),
            mountingMaps = emptyList(),
            userManuals = emptyList(),
            hasUserManuals = false,
        )
    }
}

private const val BASE_URL = "https://example.test"

private class FakeRecent : RecentVehiclesRepository {
    private val items = mutableMapOf<VehicleCatalog, List<CarSummary>>()

    fun items(catalog: VehicleCatalog): List<CarSummary> = items[catalog].orEmpty()

    override suspend fun recent(catalog: VehicleCatalog): Response<List<CarSummary>> = Response.Success(items(catalog))

    override suspend fun push(catalog: VehicleCatalog, car: CarSummary): Response<List<CarSummary>> {
        items[catalog] =
            (listOf(car) + items(catalog).filter { it.id != car.id }).take(RecentVehiclesRepository.MAX_RECENT)
        return recent(catalog)
    }

    override suspend fun remove(catalog: VehicleCatalog, carId: Int): Response<List<CarSummary>> {
        items[catalog] = items(catalog).filter { it.id != carId }
        return recent(catalog)
    }
}
