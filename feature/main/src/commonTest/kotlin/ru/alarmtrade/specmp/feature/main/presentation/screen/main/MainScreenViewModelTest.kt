package ru.alarmtrade.specmp.feature.main.presentation.screen.main

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import ru.alarmtrade.specmp.core.common.AppVersion
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.permissions.PermissionResult
import ru.alarmtrade.specmp.core.testing.testDispatchers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.authstate.domain.repository.AuthStateRepository
import ru.alarmtrade.specmp.feature.authstate.domain.repository.SessionMarkRepository
import ru.alarmtrade.specmp.feature.authstate.domain.usecase.LogoutUseCase
import ru.alarmtrade.specmp.feature.authstate.domain.usecase.ReleaseAccountStateUseCase
import ru.alarmtrade.specmp.feature.main.domain.model.MainAppUpdate
import ru.alarmtrade.specmp.feature.main.domain.model.MainAppUpdateStatus
import ru.alarmtrade.specmp.feature.main.domain.model.MainDatabaseSyncStatus
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserAppFeatures
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserCommercial
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserProfile
import ru.alarmtrade.specmp.feature.main.domain.repository.MainAppUpdateRepository
import ru.alarmtrade.specmp.feature.main.domain.repository.MainRepository
import ru.alarmtrade.specmp.feature.main.presentation.model.MainHomeAction
import ru.alarmtrade.specmp.feature.main.presentation.model.MainHomeActionGroup
import ru.alarmtrade.specmp.feature.main.presentation.model.MainNavigationTarget
import ru.alarmtrade.specmp.feature.main.presentation.model.MainProfile
import ru.alarmtrade.specmp.feature.push.testing.TestPushRegistration

class MainScreenViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()
    private val repository = FakeMainRepository()
    private val appUpdates = FakeMainAppUpdateRepository()
    private val authRepository = FakeAuthStateRepository()
    private val permissions = FakeNotificationPermissions()
    private val push = TestPushRegistration()

    private fun createViewModel() = MainScreenViewModel(
        LogoutUseCase(authRepository, ReleaseAccountStateUseCase(NoSessionMarks, emptyList())),
        repository,
        appUpdates,
        { AppVersion(name = "1.0", code = 1) },
        permissions,
        push.useCase,
        testDispatchers(dispatcher),
    )

    private fun TestScope.viewModel() = createViewModel().also { vm -> backgroundScope.launch { vm.state.collect {} } }

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `main start asks for notifications and registers the push token`() = runTest(dispatcher) {
        viewModel()

        assertEquals(1, permissions.notificationRequests)
        assertEquals(listOf("token"), push.pushTokens.sends.map { it.first })
    }

    @Test
    fun `denied notifications still register the push token`() = runTest(dispatcher) {
        permissions.result = PermissionResult.Denied(canOpenSettings = true)

        viewModel()

        assertEquals(1, push.pushTokens.sends.size)
    }

    @Test
    fun `push registration failure does not break the main screen`() = runTest(dispatcher) {
        push.pushTokens.result = Response.Error(IllegalStateException("offline"))

        val vm = viewModel()

        assertFalse(vm.state.value.isInitialLoading)
        assertEquals(MainProfile(name = "Ivan", email = "ivan@example.com"), vm.state.value.profile)
    }

    @Test
    fun `profile edited elsewhere replaces the shown one without a reload`() = runTest(dispatcher) {
        val vm = viewModel()
        val requestsBefore = repository.profileRequests

        repository.profileUpdates.emit(
            Response.Success(MainUserProfile("Пётр", "ivan@example.com", avatarUrl = NEW_AVATAR)),
        )

        assertEquals(MainProfile("Пётр", "ivan@example.com", NEW_AVATAR), vm.state.value.profile)
        assertEquals(requestsBefore, repository.profileRequests)
    }

    @Test
    fun `first subscription loads the home data`() = runTest(dispatcher) {
        repository.features = MainUserAppFeatures(hasProductSearch = true)
        val vm = viewModel()

        val state = vm.state.value
        assertFalse(state.isInitialLoading)
        assertEquals(MainProfile(name = "Ivan", email = "ivan@example.com"), state.profile)
        assertEquals(42L, state.databaseVersion)
        assertEquals(1, appUpdates.checks)
        assertEquals("1.0", state.appVersionName)
        assertTrue(MainHomeAction.ProductInfo in state.visibleActions)
    }

    @Test
    fun `main start refreshes the account once before reading features and commercial`() = runTest(dispatcher) {
        viewModel()

        assertEquals(1, repository.userDataCalls.count { it == REFRESH })
        assertEquals(REFRESH, repository.userDataCalls.first())
        assertTrue(FEATURES in repository.userDataCalls)
        assertTrue(COMMERCIAL in repository.userDataCalls)
    }

    @Test
    fun `failed account refresh still shows features and commercial without an error`() = runTest(dispatcher) {
        repository.accountRefresh = { Response.Error(IllegalStateException("offline")) }
        repository.features = MainUserAppFeatures(hasProductSearch = true, hasOrdersRequest = true)
        repository.commercial = MainUserCommercial(warehouse1CUrl = "https://1c")
        val vm = viewModel()

        val state = vm.state.value
        assertFalse(state.isInitialLoading)
        assertNull(state.userDataError)
        assertTrue(MainHomeAction.ProductInfo in state.visibleActions)
        assertEquals(MainUserCommercial(warehouse1CUrl = "https://1c"), state.userCommercial)
    }

    @Test
    fun `hanging account refresh does not block features and commercial forever`() = runTest(dispatcher) {
        repository.accountRefresh = { awaitCancellation() }
        val vm = viewModel()
        advanceUntilIdle()

        assertFalse(vm.state.value.isInitialLoading)
        assertTrue(FEATURES in repository.userDataCalls)
        assertTrue(COMMERCIAL in repository.userDataCalls)
    }

    @Test
    fun `cached profile is shown when the network fails`() = runTest(dispatcher) {
        repository.cachedProfile = MainUserProfile(
            name = "Cached",
            email = "cached@example.com",
            avatarUrl = "https://example.com/cached.jpg",
        )
        repository.profile = Response.Error(IllegalStateException("offline"))
        val vm = viewModel()

        val state = vm.state.value
        assertFalse(state.isInitialLoading)
        assertEquals(
            MainProfile(name = "Cached", email = "cached@example.com", avatarUrl = "https://example.com/cached.jpg"),
            state.profile,
        )
        assertTrue(state.userDataError != null)
    }

    @Test
    fun `opening the menu and the refresh button reload the profile`() = runTest(dispatcher) {
        val vm = viewModel()
        val before = repository.profileRequests

        vm.onMenuClicked()
        vm.onUserDataRefreshClicked()

        assertEquals(before + 2, repository.profileRequests)
    }

    @Test
    fun `opening the menu refreshes the account and then rereads the user data`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.userDataCalls.clear()

        vm.onMenuClicked()

        assertEquals(REFRESH, repository.userDataCalls.first())
        assertEquals(setOf(REFRESH, PROFILE, FEATURES, COMMERCIAL), repository.userDataCalls.toSet())
        assertEquals(4, repository.userDataCalls.size)
        assertTrue(vm.state.value.isMenuOpen)
        assertFalse(vm.state.value.isUserDataRefreshing)
    }

    @Test
    fun `refresh button refreshes the account and then rereads the user data`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.userDataCalls.clear()

        vm.onUserDataRefreshClicked()

        assertEquals(REFRESH, repository.userDataCalls.first())
        assertEquals(setOf(REFRESH, PROFILE, FEATURES, COMMERCIAL), repository.userDataCalls.toSet())
        assertEquals(4, repository.userDataCalls.size)
    }

    @Test
    fun `failed account refresh on menu open rereads cached data without an error`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.accountRefresh = { Response.Error(IllegalStateException("offline")) }
        repository.features = MainUserAppFeatures(hasProductSearch = true)
        repository.userDataCalls.clear()

        vm.onMenuClicked()

        val state = vm.state.value
        assertTrue(COMMERCIAL in repository.userDataCalls)
        assertNull(state.userDataError)
        assertFalse(state.isUserDataRefreshing)
        assertTrue(MainHomeAction.ProductInfo in state.visibleActions)
    }

    @Test
    fun `hanging account refresh on the refresh button times out and rereads data`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.accountRefresh = { awaitCancellation() }
        repository.features = MainUserAppFeatures(hasProductSearch = true)
        repository.userDataCalls.clear()

        vm.onUserDataRefreshClicked()
        assertTrue(vm.state.value.isUserDataRefreshing)
        assertEquals(listOf(REFRESH), repository.userDataCalls)

        advanceTimeBy(11.seconds)

        assertFalse(vm.state.value.isUserDataRefreshing)
        assertNull(vm.state.value.userDataError)
        assertTrue(FEATURES in repository.userDataCalls)
        assertTrue(MainHomeAction.ProductInfo in vm.state.value.visibleActions)
    }

    @Test
    fun `reopening the menu while the account refresh runs starts no second refresh`() = runTest(dispatcher) {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.accountRefresh = { gate.await().let { Response.Success(Unit) } }
        repository.userDataCalls.clear()

        vm.onMenuClicked()
        vm.onMenuDismissed()
        vm.onMenuClicked()
        vm.onMenuDismissed()
        vm.onMenuClicked()

        assertEquals(listOf(REFRESH), repository.userDataCalls)
        assertTrue(vm.state.value.isMenuOpen)
        gate.complete(Unit)
        assertEquals(1, repository.userDataCalls.count { it == REFRESH })
        assertEquals(1, repository.userDataCalls.count { it == FEATURES })

        vm.onMenuDismissed()
        vm.onMenuClicked()
        assertEquals(2, repository.userDataCalls.count { it == REFRESH })
    }

    @Test
    fun `double tap on refresh starts one account refresh and shows the progress at once`() = runTest(dispatcher) {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.accountRefresh = { gate.await().let { Response.Success(Unit) } }
        repository.userDataCalls.clear()

        vm.onUserDataRefreshClicked()
        vm.onUserDataRefreshClicked()

        assertTrue(vm.state.value.isUserDataRefreshing)
        assertEquals(listOf(REFRESH), repository.userDataCalls)
        gate.complete(Unit)
        assertEquals(1, repository.userDataCalls.count { it == REFRESH })
        assertEquals(1, repository.userDataCalls.count { it == PROFILE })
        assertFalse(vm.state.value.isUserDataRefreshing)
    }

    @Test
    fun `menu and refresh during the startup account refresh start no second refresh`() = runTest(dispatcher) {
        repository.cachedProfile = MainUserProfile(name = "Cached", email = "cached@example.com")
        val gate = CompletableDeferred<Unit>()
        repository.accountRefresh = { gate.await().let { Response.Success(Unit) } }
        val vm = viewModel()
        assertFalse(vm.state.value.isInitialLoading)

        vm.onMenuClicked()
        vm.onUserDataRefreshClicked()

        assertTrue(vm.state.value.isMenuOpen)
        assertEquals(listOf(REFRESH), repository.userDataCalls)
        gate.complete(Unit)
        assertEquals(1, repository.userDataCalls.count { it == REFRESH })
        assertEquals(1, repository.userDataCalls.count { it == FEATURES })
    }

    @Test
    fun `refresh button during the menu open refresh starts no second refresh`() = runTest(dispatcher) {
        val vm = viewModel()
        val gate = CompletableDeferred<Unit>()
        repository.accountRefresh = { gate.await().let { Response.Success(Unit) } }
        repository.userDataCalls.clear()

        vm.onMenuClicked()
        vm.onUserDataRefreshClicked()
        vm.onUserDataRefreshClicked()
        gate.complete(Unit)

        assertEquals(1, repository.userDataCalls.count { it == REFRESH })
        assertEquals(1, repository.userDataCalls.count { it == COMMERCIAL })
    }

    @Test
    fun `failed profile read ends the refresh and the next menu open refreshes again`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.profile = Response.Error(IllegalStateException("mapper"))

        vm.onMenuClicked()

        assertFalse(vm.state.value.isUserDataRefreshing)
        assertTrue(vm.state.value.userDataError != null)
        assertMenuReopenRefreshesAgain(vm)
    }

    @Test
    fun `failed features read ends the refresh and the next menu open refreshes again`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.featuresFailure = IllegalStateException("disk full")

        vm.onMenuClicked()

        assertFalse(vm.state.value.isUserDataRefreshing)
        assertTrue(vm.state.value.userDataError != null)
        assertMenuReopenRefreshesAgain(vm)
    }

    @Test
    fun `failed commercial read ends the refresh and the next menu open refreshes again`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.commercialFailure = IllegalStateException("disk full")

        vm.onMenuClicked()

        assertFalse(vm.state.value.isUserDataRefreshing)
        assertTrue(vm.state.value.userDataError != null)
        assertMenuReopenRefreshesAgain(vm)
    }

    @Test
    fun `two failed reads at once end the refresh and the refresh button works again`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.featuresFailure = IllegalStateException("socket closed")
        repository.commercialFailure = IllegalStateException("socket closed")

        vm.onUserDataRefreshClicked()

        assertFalse(vm.state.value.isUserDataRefreshing)
        repository.featuresFailure = null
        repository.commercialFailure = null
        repository.features = MainUserAppFeatures(hasProductSearch = true)
        repository.userDataCalls.clear()

        vm.onUserDataRefreshClicked()

        assertEquals(setOf(REFRESH, PROFILE, FEATURES, COMMERCIAL), repository.userDataCalls.toSet())
        assertFalse(vm.state.value.isUserDataRefreshing)
        assertNull(vm.state.value.userDataError)
        assertTrue(MainHomeAction.ProductInfo in vm.state.value.visibleActions)
    }

    @Test
    fun `failed read after a successful one keeps the loaded data and ends the refresh`() = runTest(dispatcher) {
        repository.features = MainUserAppFeatures(hasProductSearch = true)
        val vm = viewModel()
        repository.profile = Response.Success(MainUserProfile(name = "Petr", email = "petr@example.com"))
        repository.commercialFailure = IllegalStateException("disk full")

        vm.onMenuClicked()

        val state = vm.state.value
        assertFalse(state.isUserDataRefreshing)
        assertEquals(MainProfile(name = "Petr", email = "petr@example.com"), state.profile)
        assertTrue(MainHomeAction.ProductInfo in state.visibleActions)
        assertMenuReopenRefreshesAgain(vm)
    }

    @Test
    fun `account refresh and all reads failing together do not lock the refresh`() = runTest(dispatcher) {
        val vm = viewModel()
        repository.accountRefresh = { Response.Error(IllegalStateException("offline")) }
        repository.profile = Response.Error(IllegalStateException("offline"))
        repository.featuresFailure = IllegalStateException("offline")
        repository.commercialFailure = IllegalStateException("offline")

        vm.onMenuClicked()

        assertFalse(vm.state.value.isUserDataRefreshing)
        assertMenuReopenRefreshesAgain(vm)
    }

    private fun assertMenuReopenRefreshesAgain(vm: MainScreenViewModel) {
        vm.onMenuDismissed()
        repository.userDataCalls.clear()

        vm.onMenuClicked()

        assertEquals(REFRESH, repository.userDataCalls.first())
        assertEquals(setOf(REFRESH, PROFILE, FEATURES, COMMERCIAL), repository.userDataCalls.toSet())
        assertFalse(vm.state.value.isUserDataRefreshing)
    }

    @Test
    fun `feedback is the last tile and there is no chat tile`() {
        val all = MainHomeAction.visibleActions(
            features = MainUserAppFeatures(hasOrdersRequest = true, hasProductSearch = true),
            commercial = MainUserCommercial(warehouse1CUrl = "https://1c"),
        )

        assertEquals(MainHomeAction.entries, all)
        assertEquals(MainHomeAction.Feedback, all.last())
        assertTrue(all.none { it.name.contains("Chat") })
    }

    @Test
    fun `home tiles follow the owner order and tech requests stay a tool tile`() {
        val all = MainHomeAction.visibleActions(
            features = MainUserAppFeatures(hasOrdersRequest = true, hasProductSearch = true),
            commercial = MainUserCommercial(warehouse1CUrl = "https://1c"),
        )

        assertEquals(
            listOf(
                MainHomeAction.QuickMount,
                MainHomeAction.AdvancedMount,
                MainHomeAction.Configurator,
                MainHomeAction.Cars,
                MainHomeAction.ProductInfo,
                MainHomeAction.FirmwareArchive,
                MainHomeAction.CommunityMaps,
                MainHomeAction.Warehouse1C,
                MainHomeAction.MountPassports,
                MainHomeAction.TechRequests,
                MainHomeAction.Feedback,
            ),
            all,
        )
        assertEquals(MainHomeActionGroup.Tool, MainHomeAction.TechRequests.group)
        assertEquals(MainNavigationTarget.TechRequests, MainHomeAction.TechRequests.target)
    }

    @Test
    fun `home action and settings navigate`() = runTest(dispatcher) {
        val vm = viewModel()
        val effects = mutableListOf<MainScreenEffect>()
        backgroundScope.launch { vm.sideEffect.collect { effects += it } }

        vm.onMenuClicked()
        assertTrue(vm.state.value.isMenuOpen)
        vm.onSettingsClicked()
        vm.onHomeActionClicked(MainHomeAction.Cars)

        assertFalse(vm.state.value.isMenuOpen)
        assertEquals(
            listOf<MainScreenEffect>(
                MainScreenEffect.Navigate(MainNavigationTarget.Settings),
                MainScreenEffect.Navigate(MainHomeAction.Cars.target),
            ),
            effects,
        )
    }

    @Test
    fun `mount passports tool is always shown before tech requests and opens the archive`() = runTest(dispatcher) {
        val all = MainHomeAction.visibleActions(features = MainUserAppFeatures(hasProductSearch = true))
        assertEquals(all.indexOf(MainHomeAction.TechRequests) - 1, all.indexOf(MainHomeAction.MountPassports))
        assertEquals(MainHomeActionGroup.Tool, MainHomeAction.MountPassports.group)
        val vm = viewModel()
        assertTrue(MainHomeAction.MountPassports in vm.state.value.visibleActions)
        val effects = mutableListOf<MainScreenEffect>()
        backgroundScope.launch { vm.sideEffect.collect { effects += it } }

        vm.onHomeActionClicked(MainHomeAction.MountPassports)

        assertEquals(listOf<MainScreenEffect>(MainScreenEffect.Navigate(MainNavigationTarget.MountPassports)), effects)
    }

    @Test
    fun `appearance menu item closes the menu and navigates`() = runTest(dispatcher) {
        val vm = viewModel()
        val effects = mutableListOf<MainScreenEffect>()
        backgroundScope.launch { vm.sideEffect.collect { effects += it } }

        vm.onMenuClicked()
        vm.onAppearanceClicked()

        assertFalse(vm.state.value.isMenuOpen)
        assertEquals(listOf<MainScreenEffect>(MainScreenEffect.Navigate(MainNavigationTarget.Appearance)), effects)
    }

    @Test
    fun `account from the menu closes the menu and navigates`() = runTest(dispatcher) {
        val vm = viewModel()
        val effects = mutableListOf<MainScreenEffect>()
        backgroundScope.launch { vm.sideEffect.collect { effects += it } }

        vm.onMenuClicked()
        vm.onAccountClicked()

        assertFalse(vm.state.value.isMenuOpen)
        assertEquals(listOf<MainScreenEffect>(MainScreenEffect.Navigate(MainNavigationTarget.Account)), effects)
    }

    @Test
    fun `logout error is shown once and reset on return to the screen`() = runTest(dispatcher) {
        authRepository.logoutResponse = Response.Error(IllegalStateException())
        val vm = createViewModel()
        val subscription = backgroundScope.launch { vm.state.collect {} }

        vm.onLogout()
        assertIs<LCEState.Error<*>>(vm.state.value.logoutState)

        subscription.cancel()
        advanceTimeBy(10.seconds)
        backgroundScope.launch { vm.state.collect {} }

        assertNull(vm.state.value.logoutError)
    }

    @Test
    fun `successful logout keeps the button locked`() = runTest(dispatcher) {
        val vm = viewModel()

        vm.onLogout()

        assertTrue(vm.state.value.isLogoutInProgress)
    }

    @Test
    fun `desktop shows the update toast once and mobile shows the banner until dismissed`() = runTest(dispatcher) {
        val vm = viewModel()

        appUpdates.status.value = MainAppUpdateStatus(installsItself = true, update = MainAppUpdate.Available("2.2.0"))
        assertEquals("2.2.0", vm.state.value.updateToastVersion)
        assertFalse(vm.state.value.showUpdateBanner)
        vm.onUpdateToastDismissed()
        appUpdates.status.value = MainAppUpdateStatus(installsItself = true, update = MainAppUpdate.Available("2.2.1"))
        assertEquals(null, vm.state.value.updateToastVersion)

        appUpdates.status.value = MainAppUpdateStatus(installsItself = false, update = MainAppUpdate.Available("2.2.1"))
        assertTrue(vm.state.value.showUpdateBanner)
        vm.onUpdateBannerDismissed()
        assertFalse(vm.state.value.showUpdateBanner)
        assertEquals(listOf("2.2.1"), appUpdates.dismissed)
    }

    private class FakeMainAppUpdateRepository : MainAppUpdateRepository {
        val status = MutableStateFlow(MainAppUpdateStatus(installsItself = false, update = MainAppUpdate.None))
        var checks = 0
        val dismissed = mutableListOf<String>()

        override fun status(): Flow<Response<MainAppUpdateStatus>> = status.map { Response.Success(it) }

        override suspend fun check(): Response<Unit> {
            checks++
            return Response.Success(Unit)
        }

        override suspend fun download(): Response<Unit> = Response.Success(Unit)

        override suspend fun dismissedBannerVersion(): Response<String?> = Response.Success(null)

        override suspend fun dismissBanner(version: String): Response<Unit> {
            dismissed += version
            return Response.Success(Unit)
        }
    }

    private class FakeMainRepository : MainRepository {
        var features = MainUserAppFeatures()
        var profile: Response<MainUserProfile> = Response.Success(
            MainUserProfile(name = "Ivan", email = "ivan@example.com"),
        )
        var cachedProfile: MainUserProfile? = null
        var profileRequests = 0
        var accountRefresh: suspend () -> Response<Unit> = { Response.Success(Unit) }
        val userDataCalls = mutableListOf<String>()

        override suspend fun refreshUserAccount(): Response<Unit> {
            userDataCalls += REFRESH
            return accountRefresh()
        }

        override suspend fun currentUserProfile(): Response<MainUserProfile> {
            userDataCalls += PROFILE
            profileRequests++
            return profile
        }

        override suspend fun cachedUserProfile(): Response<MainUserProfile?> = Response.Success(cachedProfile)

        override suspend fun cachedUserAppFeatures(): Response<MainUserAppFeatures?> = Response.Success(null)

        override suspend fun cachedUserCommercial(): Response<MainUserCommercial?> = Response.Success(null)

        override suspend fun currentSettingsVersion(): Response<Long?> = Response.Success(1L)

        override fun synchronizeSettingsVersion(): Flow<Response<MainDatabaseSyncStatus>> = flowOf(
            Response.Success(MainDatabaseSyncStatus.InProgress.CheckingVersion),
            Response.Success(MainDatabaseSyncStatus.Finished.Success(newVersion = 42L)),
        )

        override suspend fun currentUserAppFeatures(): Response<MainUserAppFeatures> {
            userDataCalls += FEATURES
            return featuresFailure?.let { Response.Error(it) } ?: Response.Success(features)
        }

        override suspend fun currentUserCommercial(): Response<MainUserCommercial> {
            userDataCalls += COMMERCIAL
            return commercialFailure?.let { Response.Error(it) } ?: Response.Success(commercial)
        }

        var commercial = MainUserCommercial()
        var featuresFailure: Throwable? = null
        var commercialFailure: Throwable? = null

        val profileUpdates = MutableSharedFlow<Response<MainUserProfile>>()

        override fun profileUpdates(): Flow<Response<MainUserProfile>> = profileUpdates
    }

    private class FakeAuthStateRepository : AuthStateRepository {
        var logoutResponse: Response<Unit> = Response.Success(Unit)

        override fun observeIsLoggedIn(): Flow<Response<Boolean>> = flowOf(Response.Success(true))

        override suspend fun logout(): Response<Unit> = logoutResponse
    }

    private object NoSessionMarks : SessionMarkRepository {
        override suspend fun isMarked(): Response<Boolean> = Response.Success(false)

        override suspend fun mark(): Response<Unit> = Response.Success(Unit)

        override suspend fun clear(): Response<Unit> = Response.Success(Unit)
    }

    private companion object {
        const val NEW_AVATAR = "https://example.com/new.jpg"
        const val REFRESH = "refresh"
        const val PROFILE = "profile"
        const val FEATURES = "features"
        const val COMMERCIAL = "commercial"
    }
}
