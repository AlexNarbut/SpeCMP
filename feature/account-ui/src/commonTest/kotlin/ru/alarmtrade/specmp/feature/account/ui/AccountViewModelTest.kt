package ru.alarmtrade.specmp.feature.account.ui

import androidx.lifecycle.viewModelScope
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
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
import kotlinx.datetime.LocalDate
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEditError
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountEffect
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountField
import ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account.AccountViewModel
import ru.alarmtrade.specmp.feature.authstate.domain.usecase.ReleaseAccountStateUseCase

@OptIn(ExperimentalCoroutinesApi::class)
class AccountViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeAccountRepository(Response.Success(PROFILE))
    private val session = MarkedSession()
    private val closeable = CountingCloseable()
    private val notice = FakeDeletionNotice()
    private val viewModels = mutableListOf<AccountViewModel>()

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

    private fun TestScope.viewModel(): AccountViewModel = AccountViewModel(
        repository,
        ReleaseAccountStateUseCase(session, listOf(closeable)),
        notice,
        testDispatchers(dispatcher),
    ).also { vm ->
        viewModels += vm
        backgroundScope.launch { vm.state.collect {} }
    }

    private fun TestScope.loaded(): AccountViewModel = viewModel().also {
        advanceUntilIdle()
        runCurrent()
    }

    private fun TestScope.effects(vm: AccountViewModel): List<AccountEffect> =
        mutableListOf<AccountEffect>().also { list ->
            backgroundScope.launch(start = CoroutineStart.UNDISPATCHED) { vm.sideEffect.collect { list += it } }
        }

    private val AccountViewModel.profile: AccountProfile
        get() = assertIs<LCEState.Content<AccountProfile, AccountFailure>>(state.value.profile).content

    @Test
    fun `start loads the profile with the registration date`() = test {
        val vm = viewModel()
        assertEquals(LCEState.Loading, vm.state.value.profile)

        advanceUntilIdle()

        runCurrent()

        assertEquals(PROFILE, vm.profile)
    }

    @Test
    fun `load failure shows the error and retry loads again`() = test {
        repository.profile = noConnection
        val vm = loaded()
        assertEquals(LCEState.Error(AccountFailure.Network), vm.state.value.profile)

        repository.profile = Response.Success(PROFILE)
        vm.onRetry()
        advanceUntilIdle()
        runCurrent()

        assertEquals(PROFILE, vm.profile)
        assertEquals(2, repository.profileCalls)
    }

    @Test
    fun `refresh keeps the content and reports a failure once`() = test {
        val vm = loaded()
        val effects = effects(vm)
        repository.profile = noConnection

        vm.onRefresh()
        advanceUntilIdle()
        runCurrent()

        val content = assertIs<LCEState.Content<AccountProfile, AccountFailure>>(vm.state.value.profile)
        assertEquals(PROFILE, content.content)
        assertFalse(content.isUpdating)
        assertEquals(listOf<AccountEffect>(AccountEffect.RefreshFailed(AccountFailure.Network)), effects)
    }

    @Test
    fun `profile update from elsewhere replaces the shown profile`() = test {
        val vm = loaded()

        repository.profileUpdates.emit(Response.Success(PROFILE.copy(avatarUrl = "https://example.com/a.jpg")))
        advanceUntilIdle()
        runCurrent()

        assertEquals("https://example.com/a.jpg", vm.profile.avatarUrl)
    }

    @Test
    fun `save stays disabled until the name changes`() = test {
        val vm = loaded()
        vm.onEditName()
        advanceUntilIdle()
        runCurrent()
        assertFalse(vm.state.value.edit!!.changed)

        vm.onEditValueChange("  Иван   Петров ")
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()

        assertFalse(vm.state.value.edit!!.changed)
        assertTrue(repository.contactUpdates.isEmpty())
    }

    @Test
    fun `name errors appear only after a save attempt`() = test {
        val vm = loaded()
        vm.onEditName()
        vm.onEditValueChange(" ")
        advanceUntilIdle()
        runCurrent()
        assertNull(vm.state.value.edit!!.shownError)

        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()
        assertEquals(AccountEditError.NameEmpty, vm.state.value.edit!!.shownError)

        vm.onEditValueChange("Я".repeat(101))
        advanceUntilIdle()
        runCurrent()
        assertEquals(AccountEditError.NameTooLong, vm.state.value.edit!!.shownError)
        assertTrue(repository.contactUpdates.isEmpty())
    }

    @Test
    fun `saved name is normalized and keeps the phone, closes the sheet and says saved`() = test {
        val vm = loaded()
        val effects = effects(vm)
        vm.onEditName()
        vm.onEditValueChange("  Пётр    Сидоров ")

        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf("Пётр Сидоров" to "+79001234567"), repository.contactUpdates)
        assertNull(vm.state.value.edit)
        assertEquals("Пётр Сидоров", vm.profile.name)
        assertEquals(listOf<AccountEffect>(AccountEffect.Saved), effects)
    }

    @Test
    fun `phone is edited as digits and saved in international format`() = test {
        val vm = loaded()
        vm.onEditPhone()
        advanceUntilIdle()
        runCurrent()
        assertEquals("79001234567", vm.state.value.edit!!.value)

        vm.onEditValueChange("79007654321")
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf("Иван Петров" to "+79007654321"), repository.contactUpdates)
    }

    @Test
    fun `empty or short phone is not saved`() = test {
        val vm = loaded()
        vm.onEditPhone()
        vm.onEditValueChange("")
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()
        assertEquals(AccountEditError.Phone, vm.state.value.edit!!.shownError)

        vm.onEditValueChange("7900")
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()
        assertEquals(AccountEditError.Phone, vm.state.value.edit!!.shownError)
        assertTrue(repository.contactUpdates.isEmpty())
    }

    @Test
    fun `while saving the form is locked and cannot be closed`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = loaded()
        vm.onEditName()
        vm.onEditValueChange("Пётр")
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()
        assertTrue(vm.state.value.edit!!.saving)

        vm.onEditValueChange("Другое")
        vm.onEditDismiss()
        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()

        assertEquals("Пётр", vm.state.value.edit!!.value)
        gate.complete(Unit)
        advanceUntilIdle()
        runCurrent()
        assertNull(vm.state.value.edit)
        assertEquals(1, repository.contactUpdates.size)
    }

    @Test
    fun `server failure stays in the sheet with the input kept`() = test {
        repository.contactsResult = noConnection
        val vm = loaded()
        vm.onEditName()
        vm.onEditValueChange("Пётр")

        vm.onEditSave()
        advanceUntilIdle()
        runCurrent()

        val edit = vm.state.value.edit!!
        assertEquals(AccountFailure.Network, edit.failure)
        assertFalse(edit.saving)
        assertEquals("Пётр", edit.value)
        assertEquals(AccountField.Name, edit.field)
        assertEquals("Иван Петров", vm.profile.name)
    }

    @Test
    fun `delete needs the agreement checkbox`() = test {
        val vm = loaded()
        vm.onDeleteClick()
        vm.onDeleteConfirm()
        advanceUntilIdle()
        runCurrent()
        assertEquals(0, repository.deletions)

        vm.onDeleteAgreeChange(true)
        vm.onDeleteDismiss()
        advanceUntilIdle()
        runCurrent()
        assertNull(vm.state.value.delete)
    }

    @Test
    fun `successful delete releases the account state`() = test {
        val vm = loaded()
        vm.onDeleteClick()
        vm.onDeleteAgreeChange(true)

        vm.onDeleteConfirm()
        advanceUntilIdle()
        runCurrent()

        assertEquals(1, repository.deletions)
        assertEquals(1, closeable.releases)
        assertTrue(vm.state.value.delete!!.deleting)
        assertTrue(notice.consume(), "login screen gets the «account deleted» notice")
    }

    @Test
    fun `failed delete shows the error in the dialog and keeps the session`() = test {
        repository.deleteResult = serverFailure
        val vm = loaded()
        vm.onDeleteClick()
        vm.onDeleteAgreeChange(true)

        vm.onDeleteConfirm()
        advanceUntilIdle()
        runCurrent()

        val delete = vm.state.value.delete!!
        assertEquals(AccountFailure.Failed, delete.failure)
        assertFalse(delete.deleting)
        assertTrue(delete.agreed)
        assertEquals(0, closeable.releases)
        assertFalse(notice.consume())
    }

    @Test
    fun `dialog cannot be closed while deleting`() = test {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val vm = loaded()
        vm.onDeleteClick()
        vm.onDeleteAgreeChange(true)
        vm.onDeleteConfirm()
        advanceUntilIdle()
        runCurrent()

        vm.onDeleteDismiss()
        vm.onDeleteAgreeChange(false)
        advanceUntilIdle()
        runCurrent()

        assertTrue(vm.state.value.delete!!.agreed)
        assertTrue(notice.pending, "the notice is armed before the server answers: SDK logs out first")
        gate.complete(Unit)
        advanceUntilIdle()
        runCurrent()
        assertEquals(1, repository.deletions)
    }

    private companion object {
        val PROFILE = AccountProfile(
            name = "Иван Петров",
            email = "ivan@mail.ru",
            phone = "+79001234567",
            registrationDate = LocalDate(2024, 3, 12),
        )
    }
}
