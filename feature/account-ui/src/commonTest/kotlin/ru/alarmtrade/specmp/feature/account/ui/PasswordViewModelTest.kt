package ru.alarmtrade.specmp.feature.account.ui

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordError
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField
import ru.alarmtrade.specmp.feature.account.domain.model.WrongCurrentPasswordException
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordEffect
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password.PasswordViewModel

@OptIn(ExperimentalCoroutinesApi::class)
class PasswordViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeAccountRepository()
    private val viewModels = mutableListOf<PasswordViewModel>()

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

    private fun TestScope.viewModel(): PasswordViewModel =
        PasswordViewModel(repository, testDispatchers(dispatcher)).also { vm ->
            viewModels += vm
            backgroundScope.launch { vm.state.collect {} }
        }

    private fun TestScope.effects(vm: PasswordViewModel): List<PasswordEffect> =
        mutableListOf<PasswordEffect>().also { list ->
            backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { list += it } }
        }

    private fun PasswordViewModel.fill(current: String = "old-pass", new: String = "new-pass", repeat: String = new) {
        onValueChange(PasswordField.Current, current)
        onValueChange(PasswordField.New, new)
        onValueChange(PasswordField.Repeat, repeat)
    }

    @Test
    fun `field errors appear after the first attempt and then follow the input`() = test {
        val vm = viewModel()
        vm.fill(current = "", new = "123", repeat = "12")
        advanceUntilIdle()
        runCurrent()
        assertTrue(vm.state.value.errors.isEmpty())

        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()
        assertEquals(
            mapOf(
                PasswordField.Current to PasswordError.CurrentEmpty,
                PasswordField.New to PasswordError.TooShort,
                PasswordField.Repeat to PasswordError.Mismatch,
            ),
            vm.state.value.errors,
        )

        vm.fill(current = "old-pass", new = "old-pass")
        advanceUntilIdle()
        runCurrent()
        assertEquals(mapOf(PasswordField.New to PasswordError.SameAsCurrent), vm.state.value.errors)
        assertTrue(repository.passwordChanges.isEmpty())
    }

    @Test
    fun `valid form changes the password and closes with a notice`() = test {
        val vm = viewModel()
        val effects = effects(vm)
        vm.fill()

        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf("old-pass" to "new-pass"), repository.passwordChanges)
        assertEquals(listOf<PasswordEffect>(PasswordEffect.Changed), effects)
    }

    @Test
    fun `wrong current password is shown at the field until it changes`() = test {
        repository.passwordResult = Response.Error(WrongCurrentPasswordException(IllegalStateException()))
        val vm = viewModel()
        vm.fill()

        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()
        assertTrue(vm.state.value.wrongCurrent)
        assertNull(vm.state.value.failure)
        assertFalse(vm.state.value.saving)

        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()
        assertEquals(1, repository.passwordChanges.size)

        vm.onValueChange(PasswordField.Current, "old-pass2")
        advanceUntilIdle()
        runCurrent()
        assertFalse(vm.state.value.wrongCurrent)
    }

    @Test
    fun `other server errors go to the banner`() = test {
        repository.passwordResult = noConnection
        val vm = viewModel()
        vm.fill()

        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()

        assertEquals(AccountFailure.Network, vm.state.value.failure)
        assertFalse(vm.state.value.wrongCurrent)
    }

    @Test
    fun `back is ignored while saving and closes otherwise`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = viewModel()
        val effects = effects(vm)
        vm.fill()
        vm.onSubmit()
        advanceUntilIdle()
        runCurrent()

        vm.onBack()
        vm.onValueChange(PasswordField.New, "other-pass")
        advanceUntilIdle()
        runCurrent()
        assertTrue(effects.isEmpty())
        assertEquals("new-pass", vm.state.value.draft.new)

        gate.complete(Unit)
        advanceUntilIdle()
        runCurrent()
        assertEquals(listOf<PasswordEffect>(PasswordEffect.Changed), effects)
    }

    @Test
    fun `visibility toggles per field`() = test {
        val vm = viewModel()

        vm.onVisibilityToggle(PasswordField.New)
        advanceUntilIdle()
        runCurrent()
        assertEquals(setOf(PasswordField.New), vm.state.value.visible)

        vm.onVisibilityToggle(PasswordField.New)
        advanceUntilIdle()
        runCurrent()
        assertTrue(vm.state.value.visible.isEmpty())
    }
}
