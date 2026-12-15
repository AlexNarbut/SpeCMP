package ru.alarmtrade.specmp.feature.feedback.presentation

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.AppException
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.feedback.domain.model.FeedbackField
import ru.alarmtrade.specmp.feature.feedback.domain.repository.FeedbackRepository
import ru.alarmtrade.specmp.feature.feedback.presentation.model.FeedbackFailure
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackEffect
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackPhase
import ru.alarmtrade.specmp.feature.feedback.presentation.screen.feedback.FeedbackViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeFeedbackRepository()
    private val viewModels = mutableListOf<FeedbackViewModel>()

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

    private fun TestScope.viewModel(): FeedbackViewModel =
        FeedbackViewModel(repository, testDispatchers(dispatcher)).also { vm ->
            viewModels += vm
            backgroundScope.launch { vm.state.collect {} }
        }

    private fun FeedbackViewModel.fill() {
        onRatingChange(4)
        onTextChange("  Неудобный поиск\nпо марке  ")
    }

    @Test
    fun `submit with empty form shows field errors and sends nothing`() = test {
        val vm = viewModel()
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(setOf(FeedbackField.Rating, FeedbackField.Text), vm.state.value.errors)
        assertTrue(repository.sent.isEmpty())
        vm.onRatingChange(3)
        advanceUntilIdle()
        assertEquals(setOf(FeedbackField.Text), vm.state.value.errors)
    }

    @Test
    fun `success sends trimmed text and shows thanks`() = test {
        val vm = viewModel()
        vm.fill()
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(listOf("Неудобный поиск\nпо марке" to 4), repository.sent)
        assertEquals(FeedbackPhase.Done, vm.state.value.phase)
        assertTrue(vm.state.value.draft.isEmpty)
    }

    @Test
    fun `network error keeps draft and shows retry banner`() = test {
        repository.result = Response.Error(AppException(ApiError.NoConnection, RuntimeException("offline")))
        val vm = viewModel()
        vm.fill()
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(FeedbackPhase.Form, vm.state.value.phase)
        assertEquals(FeedbackFailure.Network, vm.state.value.failure)
        assertEquals(4, vm.state.value.draft.rating)
        repository.result = Response.Success(Unit)
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(FeedbackPhase.Done, vm.state.value.phase)
        assertNull(vm.state.value.failure)
    }

    @Test
    fun `other error is a send failure`() = test {
        repository.result = Response.Error(IllegalStateException("Feedback was not sent"))
        val vm = viewModel()
        vm.fill()
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(FeedbackFailure.Send, vm.state.value.failure)
    }

    @Test
    fun `double submit sends once`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = viewModel()
        vm.fill()
        vm.onSubmit()
        vm.onSubmit()
        advanceUntilIdle()
        assertEquals(FeedbackPhase.Sending, vm.state.value.phase)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, repository.sent.size)
    }

    @Test
    fun `back with draft asks to confirm, empty form closes`() = test {
        val vm = viewModel()
        val effects = mutableListOf<FeedbackEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { effects += it } }
        vm.onTextChange("текст")
        vm.onBack()
        advanceUntilIdle()
        assertTrue(vm.state.value.leaveDialog)
        assertTrue(effects.isEmpty())
        vm.onLeaveDismiss()
        advanceUntilIdle()
        assertTrue(!vm.state.value.leaveDialog)
        vm.onBack()
        vm.onLeaveConfirm()
        advanceUntilIdle()
        runCurrent()
        assertEquals(listOf<FeedbackEffect>(FeedbackEffect.Close), effects)

        val empty = viewModel()
        val emptyEffects = mutableListOf<FeedbackEffect>()
        backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { empty.sideEffect.collect { emptyEffects += it } }
        empty.onBack()
        advanceUntilIdle()
        runCurrent()
        assertEquals(listOf<FeedbackEffect>(FeedbackEffect.Close), emptyEffects)
    }

    private class FakeFeedbackRepository : FeedbackRepository {
        var result: Response<Unit> = Response.Success(Unit)
        var gate: CompletableDeferred<Unit>? = null
        val sent = mutableListOf<Pair<String, Int>>()

        override suspend fun send(text: String, rating: Int): Response<Unit> {
            sent += text to rating
            gate?.await()
            return result
        }
    }
}
