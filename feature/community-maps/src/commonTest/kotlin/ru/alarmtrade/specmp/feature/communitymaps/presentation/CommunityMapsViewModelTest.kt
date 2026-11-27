package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.page
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.CommunityMapsViewModel
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsTarget
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.maps.MapsVehicle
import ru.alarmtrade.specmp.feature.communitymaps.sportage
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.ConnectionTransport
import ru.alarmtrade.specmp.feature.device.interaction.domain.model.DeviceLinkState
import ru.alarmtrade.specmp.feature.device.interaction.testing.FakeDeviceSessionRepository
import ru.alarmtrade.specmp.feature.device.interaction.testing.testDeviceSession

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityMapsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCommunityMapsRepository()
    private val vehicles = FakeCommunityMapsVehicleRepository()
    private val viewModels = mutableListOf<CommunityMapsViewModel>()
    private val effects = mutableListOf<CommunityMapsEffect>()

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
        target: MapsTarget = MapsTarget.Car(equipmentId = 42, title = "Kia Sportage V"),
        withDevice: Boolean = false,
    ): CommunityMapsViewModel {
        val session = testDeviceSession(
            FakeDeviceSessionRepository(
                link = MutableStateFlow(if (withDevice) DeviceLinkState.READY else DeviceLinkState.DISCONNECTED),
            ),
            dispatcher = dispatcher,
            transport = ConnectionTransport.BLE.takeIf { withDevice },
        )
        val vm = CommunityMapsViewModel(session, repository, vehicles, testDispatchers(dispatcher), target)
            .also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun CommunityMapsViewModel.ids(): List<Int> = content().map { it.id }

    private fun CommunityMapsViewModel.content(): ImmutableList<CommunityMap> =
        assertIs<LCEState.Content<ImmutableList<CommunityMap>, CommunityMapsError>>(state.value.list.maps).content

    @Test
    fun carTargetLoadsFirstPageThenNextUntilEnd() = test {
        repository.firstPages += Response.Success(page(1, 2, hasMore = true))
        repository.nextPages += Response.Success(page(3, hasMore = false))
        val vm = viewModel()

        assertEquals(listOf(42), repository.firstPageCalls)
        assertEquals(listOf(1, 2), vm.ids())
        assertTrue(vm.state.value.list.canLoadMore)

        vm.onLoadMore()
        runCurrent()

        assertEquals(listOf(1, 2, 3), vm.ids())
        assertFalse(vm.state.value.list.canLoadMore)
        vm.onLoadMore()
        runCurrent()
        assertEquals(1, repository.nextPageCalls)
    }

    @Test
    fun repeatedItemsOfShiftedPageAreDropped() = test {
        repository.firstPages += Response.Success(page(1, 2, hasMore = true))
        repository.nextPages += Response.Success(page(2, 3, hasMore = false))
        val vm = viewModel()

        vm.onLoadMore()
        runCurrent()

        assertEquals(listOf(1, 2, 3), vm.ids())
    }

    @Test
    fun firstPageErrorIsFullScreenAndRetryLoads() = test {
        repository.firstPages += Response.Error(AppException(ApiError.NoConnection, IllegalStateException()))
        repository.firstPages += Response.Success(page(5, hasMore = false))
        val vm = viewModel()

        val error = assertIs<LCEState.Error<CommunityMapsError>>(vm.state.value.list.maps).error
        assertEquals(CommunityMapsError.Common(ApiError.NoConnection), error)

        vm.onRetry()
        runCurrent()

        assertEquals(listOf(5), vm.ids())
    }

    @Test
    fun nextPageErrorKeepsListAndRetryMoreLoads() = test {
        repository.firstPages += Response.Success(page(1, hasMore = true))
        repository.nextPages += Response.Error(AppException(ApiError.Timeout, IllegalStateException()))
        repository.nextPages += Response.Success(page(2, hasMore = false))
        val vm = viewModel()

        vm.onLoadMore()
        runCurrent()

        assertEquals(listOf(1), vm.ids())
        assertEquals(CommunityMapsError.Common(ApiError.Timeout), vm.state.value.list.moreError)
        assertFalse(vm.state.value.list.canLoadMore)

        vm.onRetryMore()
        runCurrent()

        assertEquals(listOf(1, 2), vm.ids())
        assertNull(vm.state.value.list.moreError)
    }

    @Test
    fun refreshReplacesListAndResetsPaging() = test {
        repository.firstPages += Response.Success(page(1, 2, hasMore = true))
        repository.firstPages += Response.Success(page(9, hasMore = false))
        val vm = viewModel()
        repository.firstPageGate = CompletableDeferred()

        vm.onRefresh()
        runCurrent()

        val refreshing = assertIs<LCEState.Content<*, *>>(vm.state.value.list.maps)
        assertTrue(refreshing.isUpdating)
        assertEquals(listOf(1, 2), vm.ids())

        repository.firstPageGate?.complete(Unit)
        runCurrent()

        assertEquals(listOf(9), vm.ids())
        assertFalse(vm.state.value.list.hasMore)
        assertEquals(listOf(42, 42), repository.firstPageCalls)
    }

    @Test
    fun refreshErrorKeepsListAndReportsEffect() = test {
        repository.firstPages += Response.Success(page(1, hasMore = false))
        repository.firstPages += Response.Error(AppException(ApiError.NoConnection, IllegalStateException()))
        val vm = viewModel()

        vm.onRefresh()
        runCurrent()

        val content = assertIs<LCEState.Content<*, *>>(vm.state.value.list.maps)
        assertFalse(content.isUpdating)
        assertEquals(listOf(1), vm.ids())
        assertEquals(
            listOf<CommunityMapsEffect>(
                CommunityMapsEffect.RefreshFailed(CommunityMapsError.Common(ApiError.NoConnection)),
            ),
            effects,
        )
    }

    @Test
    fun emptyPageIsEmptyContent() = test {
        val vm = viewModel()

        assertTrue(vm.content().isEmpty())
    }

    @Test
    fun tabWithoutSavedVehicleAsksToChoose() = test {
        val vm = viewModel(MapsTarget.LastSelected)

        assertEquals(MapsVehicle.None, vm.state.value.vehicle)
        assertTrue(repository.firstPageCalls.isEmpty())
    }

    @Test
    fun tabRestoresLastVehicleAndLoadsItsMaps() = test {
        vehicles.last = sportage
        repository.firstPages += Response.Success(page(1, hasMore = false))
        val vm = viewModel(MapsTarget.LastSelected)

        assertEquals(MapsVehicle.Selected(42, "Kia Sportage V", sportage), vm.state.value.vehicle)
        assertEquals(listOf(42), repository.firstPageCalls)
        assertEquals(listOf(1), vm.ids())
    }

    @Test
    fun pickedVehicleIsSavedAndReloadsMaps() = test {
        vehicles.last = sportage
        repository.firstPages += Response.Success(page(1, hasMore = true))
        repository.firstPages += Response.Success(page(7, hasMore = false))
        val vm = viewModel(MapsTarget.LastSelected)
        val other = sportage.copy(id = 77, brand = "Lada", model = "Vesta")

        vm.onChangeVehicle()
        runCurrent()
        assertTrue(vm.state.value.picking)

        vm.onVehiclePicked(other)
        runCurrent()

        assertFalse(vm.state.value.picking)
        assertEquals(MapsVehicle.Selected(77, "Lada Vesta", other), vm.state.value.vehicle)
        assertEquals(listOf(42, 77), repository.firstPageCalls)
        assertEquals(listOf(7), vm.ids())
        assertEquals(listOf(other), vehicles.saved)
    }

    @Test
    fun pickerDismissKeepsVehicle() = test {
        val vm = viewModel(MapsTarget.LastSelected)

        vm.onChangeVehicle()
        vm.onPickerDismiss()
        runCurrent()

        assertFalse(vm.state.value.picking)
        assertEquals(MapsVehicle.None, vm.state.value.vehicle)
        assertTrue(vehicles.saved.isEmpty())
    }

    @Test
    fun connectedDeviceNameFiltersCatalog() = test {
        val vm = viewModel(MapsTarget.LastSelected, withDevice = true)

        assertEquals("DX4G", vm.state.value.deviceName)
    }

    @Test
    fun withoutDeviceCatalogIsNotFiltered() = test {
        val vm = viewModel(MapsTarget.LastSelected)

        assertNull(vm.state.value.deviceName)
    }
}
