package ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloud

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.device.DeviceModel
import ru.alarmtrade.specmp.core.testing.FakePaneWidthStore
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.configurator.domain.model.CloudConfigurationOrder
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.model.ModelOption
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.FakeCloudRepository
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.FakeModelsRepository
import ru.alarmtrade.specmp.feature.configurator.ui.presentation.screen.cloudSummary

class CloudListViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val cloud = FakeCloudRepository()
    private val deviceModels = FakeModelsRepository()
    private val best = cloudSummary(1, rating = 5, day = 1)
    private val newest = cloudSummary(2, deviceName = "DX-4GS", day = 9)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(deviceName: String = ""): CloudListViewModel {
        val vm = CloudListViewModel(
            carId = 7,
            deviceName = deviceName,
            cloud = cloud,
            deviceModels = deviceModels,
            paneWidths = FakePaneWidthStore(),
            dispatchers = testDispatchers(dispatcher),
        )
        backgroundScope.launch { vm.state.collect {} }
        advanceUntilIdle()
        return vm
    }

    @Test
    fun `list loads for the car and is sorted best first`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()

        assertEquals(listOf(7 to ""), cloud.byCarCalls)
        assertEquals(listOf(best, newest), vm.state.value.shown)
        assertEquals(listOf("DX-4GS", "DX-9X"), vm.state.value.models.map { it.systemName })
    }

    @Test
    fun `order and model filter recompute the shown list`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()

        vm.onOrder(CloudConfigurationOrder.NEWEST)
        assertEquals(listOf(newest, best), vm.state.value.shown)

        vm.onModelFilter("DX-9X")
        assertEquals(listOf(best), vm.state.value.shown)
    }

    @Test
    fun `unit model is not a default filter, all compatible systems are shown`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel(deviceName = "FX4GAM")

        assertEquals(listOf(7 to "FX4GAM"), cloud.byCarCalls)
        assertEquals(null, vm.state.value.modelFilter)
        assertEquals(listOf(best, newest), vm.state.value.shown)
        assertEquals(listOf("DX-4GS", "DX-9X"), vm.state.value.models.map { it.systemName })
    }

    @Test
    fun `retry after error loads again`() = runTest(dispatcher) {
        cloud.list = Response.Error(IllegalStateException("offline"))
        val vm = viewModel()
        assertIs<LCEState.Error<*>>(vm.state.value.list)

        cloud.list = Response.Success(listOf(best))
        vm.onRetry()

        assertEquals(LCEState.Content(listOf(best)), vm.state.value.list)
        assertEquals(listOf(best), vm.state.value.shown)
    }

    @Test
    fun `select keeps the chosen id`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onSelect(2)

        assertEquals(2, vm.state.value.selectedId)
    }

    @Test
    fun `model chip shows full names from the model list and filters by the system name`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()
        assertEquals(
            listOf(ModelOption("DX-4GS", "DX-4GS"), ModelOption("DX-9X", "Pro (DX-9X)")),
            vm.state.value.models,
        )

        vm.onModelFilter("DX-9X")

        assertEquals("Pro (DX-9X)", vm.state.value.modelFilterName)
        assertEquals(listOf(best), vm.state.value.shown)
        assertEquals(listOf(7 to ""), cloud.byCarCalls)
    }

    @Test
    fun `manual model filter narrows the list of a unit and can be cleared`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel(deviceName = "DX-9X")

        vm.onModelFilter("DX-4GS")
        assertEquals(listOf(newest), vm.state.value.shown)

        vm.onModelFilter(null)
        assertEquals(null, vm.state.value.modelFilterName)
        assertEquals(listOf(best, newest), vm.state.value.shown)
        assertEquals(listOf(7 to "DX-9X"), cloud.byCarCalls)
    }

    @Test
    fun `ambiguous or unknown system name is shown as is`() = runTest(dispatcher) {
        deviceModels.models = Response.Success(
            listOf(DeviceModel("X-1000BT", "X-1000 BT (X-1000BT)"), DeviceModel("X-1000BT", "Mini (X-1000BT)")),
        )
        cloud.list =
            Response.Success(listOf(cloudSummary(1, deviceName = "X-1000BT"), cloudSummary(2, deviceName = "DX-77")))
        val vm = viewModel()

        assertEquals(listOf(ModelOption("DX-77", "DX-77"), ModelOption("X-1000BT", "X-1000BT")), vm.state.value.models)
    }

    @Test
    fun `model list failure keeps system names and no error on screen`() = runTest(dispatcher) {
        deviceModels.models = Response.Error(IllegalStateException("offline"))
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()

        assertEquals(LCEState.Content(listOf(newest, best)), vm.state.value.list)
        assertEquals(listOf(ModelOption("DX-4GS", "DX-4GS"), ModelOption("DX-9X", "DX-9X")), vm.state.value.models)
    }

    @Test
    fun `list does not wait for the model list, names arrive later`() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        deviceModels.modelsGate = gate
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()
        assertEquals(listOf("DX-4GS", "DX-9X"), vm.state.value.models.map { it.name })

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("DX-4GS", "Pro (DX-9X)"), vm.state.value.models.map { it.name })
    }

    @Test
    fun `retry does not reload the model list`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(best))
        val vm = viewModel()

        vm.onRetry()

        assertEquals(1, deviceModels.modelsCalls)
        assertEquals(listOf(ModelOption("DX-9X", "Pro (DX-9X)")), vm.state.value.models)
    }

    @Test
    fun `cards show the full model name, unknown stays as is`() = runTest(dispatcher) {
        cloud.list = Response.Success(listOf(newest, best))
        val vm = viewModel()

        assertEquals("Pro (DX-9X)", vm.state.value.modelName(best.deviceName))
        assertEquals("DX-4GS", vm.state.value.modelName(newest.deviceName))
        assertEquals("DX-77", vm.state.value.modelName("DX-77"))
    }
}
