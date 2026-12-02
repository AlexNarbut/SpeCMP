package ru.alarmtrade.specmp.feature.main.data.repository

import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.common.core.serialization.LongWrapper
import ru.alarmtrade.specialist.domain.appUpdates.SettingsUpdatingStatus
import ru.alarmtrade.specialist.domain.user.User
import ru.alarmtrade.specialist.domain.user.UserAccountRoleInformation
import ru.alarmtrade.specialist.domain.user.UserAppFeature
import ru.alarmtrade.specialist.domain.user.UserCommercial
import ru.alarmtrade.specialist.domain.user.UserCompetencyLevel
import ru.alarmtrade.specialist.domain.user.UserContactInformation
import ru.alarmtrade.specialist.domain.user.UserRole
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.core.network.monitor.NetworkMonitor
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.main.domain.model.MainDatabaseSyncStatus
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserAppFeatures
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserCommercial
import ru.alarmtrade.specmp.feature.main.domain.model.MainUserProfile

class SpecialistMainRepositoryTest {
    private val dataSource = FakeMainDataSource()
    private val userCache = FakeMainUserCache()
    private val networkMonitor = object : NetworkMonitor {
        override val isAvailable = MutableStateFlow(true)
    }
    private val accountRepository = FakeAccountRepository(
        Response.Success(AccountProfile(name = "Иван Иванов", email = "ivan@mail.ru", avatarUrl = AVATAR)),
    )
    private val repository = SpecialistMainRepository(
        dataSource = dataSource,
        accountRepository = accountRepository,
        userCache = userCache,
        networkMonitor = networkMonitor,
        clock = object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(NOW_MILLIS)
        },
    )

    @Test
    fun `uploaded avatar url updates the cached profile`() = runTest {
        userCache.profile = MainUserProfile(name = "Иван", email = "ivan@mail.ru", avatarUrl = AVATAR)
        accountRepository.avatarResult = Response.Success(NEW_AVATAR)

        val result = repository.uploadAvatar(ByteArray(2), "avatar.jpg", "image/jpeg")

        assertEquals(Response.Success(NEW_AVATAR), result)
        assertEquals(NEW_AVATAR, userCache.profile?.avatarUrl)
        assertEquals(listOf(Triple(2, "avatar.jpg", "image/jpeg")), accountRepository.uploadedAvatars)
    }

    @Test
    fun `same avatar url gets a revision so the old image is not shown from the image cache`() = runTest {
        userCache.profile = MainUserProfile(name = "Иван", email = "ivan@mail.ru", avatarUrl = AVATAR)
        accountRepository.avatarResult = Response.Success(AVATAR)

        val result = repository.uploadAvatar(ByteArray(1), "avatar.jpg", "image/jpeg")

        val revised = "$AVATAR?specmp_v=$NOW_MILLIS"
        assertEquals(Response.Success(revised), result)
        assertEquals(revised, userCache.profile?.avatarUrl)
    }

    @Test
    fun `profile refresh keeps the avatar revision while the server url is the same`() = runTest {
        userCache.profile = MainUserProfile(name = "Иван", email = "ivan@mail.ru", avatarUrl = "$AVATAR?specmp_v=1")

        val profile = assertIs<Response.Success<MainUserProfile>>(repository.currentUserProfile()).value

        assertEquals("$AVATAR?specmp_v=1", profile.avatarUrl)

        accountRepository.profile = Response.Success(AccountProfile("Иван", "ivan@mail.ru", avatarUrl = NEW_AVATAR))
        assertEquals(
            NEW_AVATAR,
            assertIs<Response.Success<MainUserProfile>>(repository.currentUserProfile()).value.avatarUrl,
        )
    }

    @Test
    fun `avatar upload failure keeps the cached profile`() = runTest {
        val cached = MainUserProfile(name = "Иван", email = "ivan@mail.ru", avatarUrl = AVATAR)
        userCache.profile = cached
        val failure = IllegalStateException("too large")
        accountRepository.avatarResult = Response.Error(failure)

        assertSame(
            failure,
            assertIs<Response.Error>(repository.uploadAvatar(ByteArray(1), "a.jpg", "image/jpeg")).exception,
        )
        assertEquals(cached, userCache.profile)
    }

    @Test
    fun `user profile comes from the account repository`() = runTest {
        assertEquals(
            Response.Success(MainUserProfile(name = "Иван Иванов", email = "ivan@mail.ru", avatarUrl = AVATAR)),
            repository.currentUserProfile(),
        )

        val failure = IllegalStateException("no profile")
        accountRepository.profile = Response.Error(failure)
        assertSame(failure, assertIs<Response.Error>(repository.currentUserProfile()).exception)
    }

    @Test
    fun `successful user data is cached and a failure keeps the cache`() = runTest {
        repository.currentUserProfile()
        assertEquals(
            Response.Success(MainUserProfile(name = "Иван Иванов", email = "ivan@mail.ru", avatarUrl = AVATAR)),
            repository.cachedUserProfile(),
        )

        accountRepository.profile = Response.Error(IllegalStateException("offline"))
        repository.currentUserProfile()
        assertEquals(
            Response.Success(MainUserProfile(name = "Иван Иванов", email = "ivan@mail.ru", avatarUrl = AVATAR)),
            repository.cachedUserProfile(),
        )
    }

    @Test
    fun `settings version is unwrapped`() = runTest {
        dataSource.settingsVersion = SpecialistResponse.Success(LongWrapper(42))

        assertEquals(Response.Success(42L), repository.currentSettingsVersion())
    }

    @Test
    fun `missing settings version on a fresh install is not an error`() = runTest {
        dataSource.settingsVersion = SpecialistResponse.Error.General(Exception("settingsVersion not found"))

        assertEquals(Response.Success(null), repository.currentSettingsVersion())
    }

    @Test
    fun `other settings version failures stay errors`() = runTest {
        dataSource.settingsVersion = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val result = assertIs<Response.Error>(repository.currentSettingsVersion())

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `synchronization offline is an error, not no-updates`() = runTest {
        networkMonitor.isAvailable.value = false

        val result = assertIs<Response.Error>(repository.synchronizeSettingsVersion().toList().single())

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `synchronization stages map to domain statuses`() = runTest {
        dataSource.synchronization = flowOf(
            SpecialistResponse.Success(SettingsUpdatingStatus.CheckLocalVersion()),
            SpecialistResponse.Success(SettingsUpdatingStatus.DownloadingNewVersion(newVersion = 7)),
            SpecialistResponse.Success(SettingsUpdatingStatus.UpdateFromDownloadedFileStarted(newVersion = 7)),
            SpecialistResponse.Success(SettingsUpdatingStatus.FinishedSuccess(newVersion = 7)),
        )

        assertEquals(
            listOf(
                Response.Success(MainDatabaseSyncStatus.InProgress.CheckingVersion),
                Response.Success(MainDatabaseSyncStatus.InProgress.Downloading),
                Response.Success(MainDatabaseSyncStatus.InProgress.Applying),
                Response.Success(MainDatabaseSyncStatus.Finished.Success(newVersion = 7)),
            ),
            repository.synchronizeSettingsVersion().toList(),
        )
    }

    @Test
    fun `incompatible settings version reports the required app version`() = runTest {
        dataSource.synchronization = flowOf(
            SpecialistResponse.Success(
                SettingsUpdatingStatus.FinishedVersionNotCompatible(newVersion = 9, minRequiredAppVersion = 150),
            ),
        )

        assertEquals(
            listOf(Response.Success(MainDatabaseSyncStatus.Finished.NotCompatible(minRequiredAppVersion = 150))),
            repository.synchronizeSettingsVersion().toList(),
        )
    }

    @Test
    fun `synchronization that throws ends with an error instead of crashing`() = runTest {
        val failure = IllegalStateException("db locked")
        dataSource.synchronization = flow {
            emit(SpecialistResponse.Success(SettingsUpdatingStatus.CheckLocalVersion()))
            throw failure
        }

        val emitted = repository.synchronizeSettingsVersion().toList()

        assertEquals(Response.Success(MainDatabaseSyncStatus.InProgress.CheckingVersion), emitted.first())
        assertSame(failure, assertIs<Response.Error>(emitted.last()).exception)
    }

    @Test
    fun `account refresh asks the sdk once and succeeds`() = runTest {
        dataSource.refreshedUser = SpecialistResponse.Success(sdkUser())

        assertEquals(Response.Success(Unit), repository.refreshUserAccount())
        assertEquals(1, dataSource.refreshes)
    }

    @Test
    fun `account refresh failure is returned as an error`() = runTest {
        dataSource.refreshedUser = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        assertIs<Response.Error>(repository.refreshUserAccount())
    }

    @Test
    fun `account refresh that throws ends with an error instead of crashing`() = runTest {
        dataSource.refreshCrash = IllegalStateException("socket closed")

        assertIs<Response.Error>(repository.refreshUserAccount())
    }

    @Test
    fun `user features and commercial data map to domain`() = runTest {
        dataSource.appFeatures = SpecialistResponse.Success(listOf(UserAppFeature.PRODUCT_SEARCH))
        dataSource.commercial = SpecialistResponse.Success(UserCommercial(warehouse1CUrl = "https://1c"))

        assertEquals(
            Response.Success(MainUserAppFeatures(hasProductSearch = true)),
            repository.currentUserAppFeatures(),
        )
        assertEquals(Response.Success(MainUserCommercial("https://1c")), repository.currentUserCommercial())

        dataSource.commercial = SpecialistResponse.Success(null)
        assertEquals(Response.Success(MainUserCommercial()), repository.currentUserCommercial())
    }

    @Test
    fun `profile read that throws in the account repository ends with an error`() = runTest {
        val failure = IllegalStateException("mapper")
        accountRepository.profileCrash = failure

        assertSame(failure, assertIs<Response.Error>(repository.currentUserProfile()).exception)
    }

    @Test
    fun `profile read that throws on the cached avatar lookup ends with an error`() = runTest {
        val failure = IllegalStateException("settings corrupted")
        userCache.readCrash = failure

        assertSame(failure, assertIs<Response.Error>(repository.currentUserProfile()).exception)
    }

    @Test
    fun `profile read that throws on the cache write after a loaded profile ends with an error`() = runTest {
        val failure = IllegalStateException("disk full")
        userCache.saveCrash = failure

        assertSame(failure, assertIs<Response.Error>(repository.currentUserProfile()).exception)
    }

    @Test
    fun `features read that throws in the data source ends with an error`() = runTest {
        val failure = IllegalStateException("socket closed")
        dataSource.appFeaturesCrash = failure

        assertSame(failure, assertIs<Response.Error>(repository.currentUserAppFeatures()).exception)
    }

    @Test
    fun `features read that throws on the cache write after mapping ends with an error`() = runTest {
        dataSource.appFeatures = SpecialistResponse.Success(listOf(UserAppFeature.PRODUCT_SEARCH))
        userCache.saveCrash = IllegalStateException("disk full")

        assertIs<Response.Error>(repository.currentUserAppFeatures())
        assertEquals(null, userCache.features)
    }

    @Test
    fun `commercial read that throws in the data source ends with an error`() = runTest {
        val failure = IllegalStateException("socket closed")
        dataSource.commercialCrash = failure

        assertSame(failure, assertIs<Response.Error>(repository.currentUserCommercial()).exception)
    }

    @Test
    fun `commercial read that throws on the cache write after mapping ends with an error`() = runTest {
        dataSource.commercial = SpecialistResponse.Success(UserCommercial(warehouse1CUrl = "https://1c"))
        userCache.saveCrash = IllegalStateException("disk full")

        assertIs<Response.Error>(repository.currentUserCommercial())
        assertEquals(null, userCache.commercial)
    }

    @Test
    fun `user data reads recover once the failure is gone`() = runTest {
        dataSource.appFeaturesCrash = IllegalStateException("socket closed")
        dataSource.commercialCrash = IllegalStateException("socket closed")
        assertIs<Response.Error>(repository.currentUserAppFeatures())
        assertIs<Response.Error>(repository.currentUserCommercial())

        dataSource.appFeaturesCrash = null
        dataSource.commercialCrash = null

        assertEquals(Response.Success(MainUserAppFeatures()), repository.currentUserAppFeatures())
        assertEquals(Response.Success(MainUserCommercial()), repository.currentUserCommercial())
    }

    @Test
    fun `cancellation of user data reads is not turned into an error`() = runTest {
        accountRepository.profileCrash = CancellationException("left the screen")
        dataSource.appFeaturesCrash = CancellationException("left the screen")
        dataSource.commercialCrash = CancellationException("left the screen")

        assertFailsWith<CancellationException> { repository.currentUserProfile() }
        assertFailsWith<CancellationException> { repository.currentUserAppFeatures() }
        assertFailsWith<CancellationException> { repository.currentUserCommercial() }
    }

    private fun sdkUser() = User(
        id = 1,
        login = "ivan",
        userContactInformation = UserContactInformation("Иван", "", "", "", ""),
        userAccountRoleInformation = UserAccountRoleInformation(UserRole.INSTALLER, true, UserCompetencyLevel.JUNIOR),
        registrationDate = LocalDateTime(2026, 1, 1, 0, 0),
        lastLoginDate = LocalDateTime(2026, 1, 1, 0, 0),
        commercial = null,
    )

    private companion object {
        const val AVATAR = "https://example.com/avatar.jpg"
        const val NEW_AVATAR = "https://example.com/avatar-new.jpg"
        const val NOW_MILLIS = 1_700_000_000_000L
    }
}
