package ru.alarmtrade.specmp.feature.communitymaps.presentation

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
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
import ru.alarmtrade.specmp.feature.communitymaps.communityMap
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.CommunityMap
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError
import ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.map.CommunityMapViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class CommunityMapViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeCommunityMapsRepository()
    private val viewModels = mutableListOf<CommunityMapViewModel>()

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

    private fun TestScope.viewModel(id: Int = 5): CommunityMapViewModel {
        val vm = CommunityMapViewModel(repository, testDispatchers(dispatcher), id).also { viewModels += it }
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.state.collect {} }
        runCurrent()
        return vm
    }

    @Test
    fun loadsMapById() = test {
        repository.maps += Response.Success(communityMap(5, photos = 3))
        val vm = viewModel()

        val map = assertIs<LCEState.Content<CommunityMap, CommunityMapsError>>(vm.state.value.map).content
        assertEquals(5, map.id)
        assertEquals(listOf(5), repository.mapCalls)
    }

    @Test
    fun errorThenRetry() = test {
        repository.maps += Response.Error(AppException(ApiError.ServerError, IllegalStateException()))
        repository.maps += Response.Success(communityMap(5))
        val vm = viewModel()

        val error = assertIs<LCEState.Error<CommunityMapsError>>(vm.state.value.map).error
        assertEquals(CommunityMapsError.Common(ApiError.ServerError), error)

        vm.onRetry()
        runCurrent()

        assertIs<LCEState.Content<CommunityMap, CommunityMapsError>>(vm.state.value.map)
        assertEquals(listOf(5, 5), repository.mapCalls)
    }

    @Test
    fun unknownFailureIsUnknownError() = test {
        repository.maps += Response.Error(IllegalStateException("boom"))
        val vm = viewModel()

        assertEquals(CommunityMapsError.Unknown, assertIs<LCEState.Error<CommunityMapsError>>(vm.state.value.map).error)
    }

    @Test
    fun galleryOpensFollowsSwipesAndCloses() = test {
        repository.maps += Response.Success(communityMap(5, photos = 3))
        val vm = viewModel()

        vm.onPhotoOpen(1)
        runCurrent()
        assertEquals(1, vm.state.value.viewer)

        vm.onViewerChange(2)
        runCurrent()
        assertEquals(2, vm.state.value.viewer)

        vm.onViewerClose()
        vm.onViewerChange(0)
        runCurrent()
        assertNull(vm.state.value.viewer)
    }
}
