package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus
import ru.alarmtrade.specmp.feature.communitymaps.mapRequest
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestGroups
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsEffect
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.requests.MapRequestsViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class MapRequestsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeMapRequestsRepository()
    private val viewModels = mutableListOf<MapRequestsViewModel>()
    private val effects = mutableListOf<MapRequestsEffect>()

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

    private fun TestScope.viewModel(): MapRequestsViewModel {
        val vm = MapRequestsViewModel(repository, testDispatchers(dispatcher)).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        runCurrent()
        return vm
    }

    private fun MapRequestsViewModel.content(): LCEState.Content<MapRequestGroups, CommunityMapsError> =
        assertIs<LCEState.Content<MapRequestGroups, CommunityMapsError>>(state.value.requests)

    private fun MapRequestsViewModel.ids(): List<Int> = content().content.let {
        it.needsAction + it.others
    }.map { it.id }

    private fun failure(error: ApiError) = Response.Error(AppException(error, IllegalStateException()))

    private val sample = listOf(
        mapRequest(1, MapRequestStatus.PUBLISHED, day = 3),
        mapRequest(2, MapRequestStatus.DRAFT, day = 2),
        mapRequest(3, MapRequestStatus.REVISION, day = 1),
    )

    @Test
    fun showsSkeletonsUntilAllRequestsArrive() = test {
        repository.gate = CompletableDeferred()
        repository.responses += Response.Success(sample)
        val vm = viewModel()

        assertEquals(LCEState.Loading, vm.state.value.requests)
        assertEquals(0, vm.state.value.needsActionCount)

        repository.gate?.complete(Unit)
        runCurrent()

        assertEquals(1, repository.calls)
        assertEquals(listOf(2, 3, 1), vm.ids())
    }

    @Test
    fun needsActionCountIsDraftsAndRevisions() = test {
        repository.responses += Response.Success(sample)
        val vm = viewModel()

        assertEquals(2, vm.state.value.needsActionCount)
    }

    @Test
    fun noRequestsIsEmptyContent() = test {
        val vm = viewModel()

        assertTrue(vm.content().content.isEmpty)
        assertEquals(0, vm.state.value.needsActionCount)
    }

    @Test
    fun firstLoadErrorIsFullScreenAndRetryLoads() = test {
        repository.responses += failure(ApiError.NoConnection)
        repository.responses += Response.Success(sample)
        val vm = viewModel()

        val error = assertIs<LCEState.Error<CommunityMapsError>>(vm.state.value.requests).error
        assertEquals(CommunityMapsError.Common(ApiError.NoConnection), error)
        assertFalse(vm.state.value.offline)

        vm.onRetry()
        runCurrent()

        assertEquals(listOf(2, 3, 1), vm.ids())
    }

    @Test
    fun refreshWithoutNetworkKeepsLoadedRequestsWithOfflineBanner() = test {
        repository.responses += Response.Success(sample)
        repository.responses += failure(ApiError.NoConnection)
        val vm = viewModel()

        vm.onRefresh()
        runCurrent()

        assertEquals(listOf(2, 3, 1), vm.ids())
        assertFalse(vm.content().isUpdating)
        assertTrue(vm.state.value.offline)
        assertEquals(2, vm.state.value.needsActionCount)
        assertTrue(effects.isEmpty())
    }

    @Test
    fun timeoutIsAlsoOffline() = test {
        repository.responses += Response.Success(sample)
        repository.responses += failure(ApiError.Timeout)
        val vm = viewModel()

        vm.onRefresh()
        runCurrent()

        assertTrue(vm.state.value.offline)
    }

    @Test
    fun retryFromOfflineBannerReplacesListAndHidesBanner() = test {
        repository.responses += Response.Success(sample)
        repository.responses += failure(ApiError.NoConnection)
        repository.responses += Response.Success(listOf(mapRequest(9, MapRequestStatus.REVIEW)))
        val vm = viewModel()
        vm.onRefresh()
        runCurrent()

        vm.onRetry()
        runCurrent()

        assertEquals(listOf(9), vm.ids())
        assertFalse(vm.state.value.offline)
        assertEquals(0, vm.state.value.needsActionCount)
    }

    @Test
    fun serverErrorOnRefreshKeepsListAndReportsOnce() = test {
        repository.responses += Response.Success(sample)
        repository.responses += failure(ApiError.ServerError)
        val vm = viewModel()

        vm.onRefresh()
        runCurrent()

        assertEquals(listOf(2, 3, 1), vm.ids())
        assertFalse(vm.state.value.offline)
        assertFalse(vm.content().isUpdating)
        assertEquals(
            listOf<MapRequestsEffect>(MapRequestsEffect.RefreshFailed(CommunityMapsError.Common(ApiError.ServerError))),
            effects,
        )
    }

    @Test
    fun refreshShowsIndicatorOverListUntilAnswer() = test {
        repository.responses += Response.Success(sample)
        val vm = viewModel()
        repository.gate = CompletableDeferred()
        repository.responses += Response.Success(sample.take(1))

        vm.onRefresh()
        runCurrent()

        assertTrue(vm.content().isUpdating)
        assertEquals(listOf(2, 3, 1), vm.ids())

        repository.gate?.complete(Unit)
        runCurrent()

        assertFalse(vm.content().isUpdating)
        assertEquals(listOf(1), vm.ids())
    }

    @Test
    fun savedOrSubmittedRequestUpdatesShownList() = test {
        repository.responses += Response.Success(sample)
        val vm = viewModel()

        repository.emit(sample + mapRequest(4, MapRequestStatus.DRAFT, day = 5))
        runCurrent()
        assertEquals(listOf(4, 2, 3, 1), vm.ids())

        repository.emit(sample.map { if (it.id == 2) it.copy(status = MapRequestStatus.REVIEW) else it })
        runCurrent()
        assertEquals(listOf(3), vm.content().content.needsAction.map { it.id })
    }

    @Test
    fun updatesBeforeFirstLoadAreIgnored() = test {
        repository.gate = CompletableDeferred()
        repository.responses += Response.Success(sample)
        val vm = viewModel()

        repository.emit(listOf(mapRequest(9, MapRequestStatus.DRAFT)))
        runCurrent()
        assertEquals(LCEState.Loading, vm.state.value.requests)
    }
}
