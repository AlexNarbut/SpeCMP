package ru.alarmtrade.specmp.feature.account.data.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import ru.alarmtrade.common.core.exceptions.NetworkIsNotAvailableException
import ru.alarmtrade.common.core.response.Response as SpecialistResponse
import ru.alarmtrade.specialist.domain.errors.AuthFailure
import ru.alarmtrade.specialist.domain.errors.InvalidApiRequestParameters
import ru.alarmtrade.specialist.domain.errors.TokenIsExpired
import ru.alarmtrade.specialist.domain.user.User
import ru.alarmtrade.specialist.domain.user.UserAccountRoleInformation
import ru.alarmtrade.specialist.domain.user.UserCompetencyLevel
import ru.alarmtrade.specialist.domain.user.UserContactInformation
import ru.alarmtrade.specialist.domain.user.UserContactInformationUpdate
import ru.alarmtrade.specialist.domain.user.UserRole
import ru.alarmtrade.specmp.core.common.ApiError
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.core.common.appError
import ru.alarmtrade.specmp.feature.account.data.datasource.AccountDataSource
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.domain.model.WrongCurrentPasswordException

class SpecialistAccountRepositoryTest {
    private var userResponse: SpecialistResponse<User> = SpecialistResponse.Success(user())
    private var avatarResponse: SpecialistResponse<String> = SpecialistResponse.Success(AVATAR_URL)
    private var contactsResponse: SpecialistResponse<Unit> = SpecialistResponse.Success(Unit)
    private var passwordResponse: SpecialistResponse<Unit> = SpecialistResponse.Success(Unit)
    private var deleteResponse: SpecialistResponse<Unit> = SpecialistResponse.Success(Unit)
    private val uploadedAvatars = mutableListOf<Triple<Int, String, String>>()
    private val contactUpdates = mutableListOf<UserContactInformationUpdate>()
    private val passwordChanges = mutableListOf<Pair<String, String>>()
    private var deletions = 0
    private val repository = SpecialistAccountRepository(
        object : AccountDataSource {
            override suspend fun currentUser(): SpecialistResponse<User> = userResponse

            override suspend fun refreshUser(): SpecialistResponse<User> = userResponse

            override suspend fun changeContacts(update: UserContactInformationUpdate): SpecialistResponse<Unit> {
                contactUpdates += update
                if (contactsResponse is SpecialistResponse.Success) {
                    userResponse =
                        SpecialistResponse.Success(user(fullName = update.fullName, phone = update.phoneNumber))
                }
                return contactsResponse
            }

            override suspend fun changePassword(oldPassword: String, newPassword: String): SpecialistResponse<Unit> {
                passwordChanges += oldPassword to newPassword
                return passwordResponse
            }

            override suspend fun deleteUser(): SpecialistResponse<Unit> {
                deletions++
                return deleteResponse
            }

            override suspend fun uploadAvatar(
                bytes: ByteArray,
                fileName: String,
                mimeType: String,
            ): SpecialistResponse<String> {
                uploadedAvatars += Triple(bytes.size, fileName, mimeType)
                return avatarResponse
            }
        },
        clock = object : Clock {
            override fun now(): Instant = Instant.fromEpochMilliseconds(NOW)
        },
    )

    @Test
    fun `contacts update sends both fields with the current extra contacts and returns the fresh profile`() = runTest {
        userResponse = SpecialistResponse.Success(user(company = "ООО Ромашка"))
        val emitted = async(start = CoroutineStart.UNDISPATCHED) { repository.profileUpdates.first() }

        val result = repository.updateContacts("Пётр Петров", "+79001112233")

        val profile = assertIs<Response.Success<AccountProfile>>(result).value
        assertEquals("Пётр Петров", profile.name)
        assertEquals("+79001112233", profile.phone)
        assertEquals(Response.Success(profile), emitted.await())
        val update = contactUpdates.single()
        assertEquals("Пётр Петров", update.fullName)
        assertEquals("+79001112233", update.phoneNumber)
        assertEquals("ООО Ромашка", update.company)
    }

    @Test
    fun `contacts update failure keeps the SDK error and emits nothing`() = runTest {
        val failure = InvalidApiRequestParameters("bad phone")
        contactsResponse = SpecialistResponse.Error.General(failure)
        val emitted = mutableListOf<Response<AccountProfile>>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { repository.profileUpdates.toList(emitted) }

        val result = assertIs<Response.Error>(repository.updateContacts("Иван Иванов", "+7"))

        collector.cancel()
        assertSame(failure, result.exception)
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `late subscriber gets the last update until the session is released`() = runTest {
        repository.updateContacts("Пётр Петров", "+79001112233")

        val replayed = assertIs<Response.Success<AccountProfile>>(repository.profileUpdates.first()).value
        assertEquals("Пётр Петров", replayed.name)

        repository.release()
        val emitted = mutableListOf<Response<AccountProfile>>()
        val collector = launch(start = CoroutineStart.UNDISPATCHED) { repository.profileUpdates.toList(emitted) }
        collector.cancel()
        assertTrue(emitted.isEmpty())
    }

    @Test
    fun `contacts update without network is a no-connection error`() = runTest {
        contactsResponse = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val result = assertIs<Response.Error>(repository.updateContacts("Иван Иванов", "+79000000000"))

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `password change passes both passwords`() = runTest {
        assertEquals(Response.Success(Unit), repository.changePassword("old-pass", "new-pass"))
        assertEquals(listOf("old-pass" to "new-pass"), passwordChanges)
    }

    @Test
    fun `password change rejected by the server means a wrong current password`() = runTest {
        passwordResponse = SpecialistResponse.Error.General(InvalidApiRequestParameters("wrong password"))

        val result = assertIs<Response.Error>(repository.changePassword("old-pass", "new-pass"))

        assertIs<WrongCurrentPasswordException>(result.exception)
    }

    @Test
    fun `password change auth failure means a wrong current password`() = runTest {
        passwordResponse = SpecialistResponse.Error.General(AuthFailure("auth"))

        assertIs<WrongCurrentPasswordException>(assertIs<Response.Error>(repository.changePassword("a", "b")).exception)
    }

    @Test
    fun `password change without network stays a no-connection error`() = runTest {
        passwordResponse = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val result = assertIs<Response.Error>(repository.changePassword("old-pass", "new-pass"))

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `account deletion calls the SDK once`() = runTest {
        assertEquals(Response.Success(Unit), repository.deleteAccount())
        assertEquals(1, deletions)
    }

    @Test
    fun `account deletion failure keeps the SDK error`() = runTest {
        val failure = InvalidApiRequestParameters("not deleted")
        deleteResponse = SpecialistResponse.Error.General(failure)

        assertSame(failure, assertIs<Response.Error>(repository.deleteAccount()).exception)
    }

    @Test
    fun `profile takes the registration date`() = runTest {
        val profile = assertIs<Response.Success<AccountProfile>>(repository.currentProfile()).value

        assertEquals(LocalDate(2026, 1, 1), profile.registrationDate)
    }

    @Test
    fun `avatar upload passes the image and returns the new url`() = runTest {
        val result = repository.uploadAvatar(ByteArray(3), "avatar.jpg", "image/jpeg")

        assertEquals(Response.Success("$AVATAR_URL?specmp_v=$NOW"), result)
        assertEquals(listOf(Triple(3, "avatar.jpg", "image/jpeg")), uploadedAvatars)
    }

    @Test
    fun `avatar upload announces the profile with the new avatar`() = runTest {
        val emitted = async(start = CoroutineStart.UNDISPATCHED) { repository.profileUpdates.first() }

        repository.uploadAvatar(ByteArray(3), "avatar.jpg", "image/jpeg")

        assertEquals(
            "$AVATAR_URL?specmp_v=$NOW",
            assertIs<Response.Success<AccountProfile>>(emitted.await()).value.avatarUrl,
        )
    }

    @Test
    fun `avatar upload without network becomes a common no-connection error`() = runTest {
        avatarResponse = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val result = assertIs<Response.Error>(repository.uploadAvatar(ByteArray(1), "a.jpg", "image/jpeg"))

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `avatar upload server failure keeps the SDK exception and message`() = runTest {
        val failure = TokenIsExpired("file is too large")
        avatarResponse = SpecialistResponse.Error.General(failure)

        val result = assertIs<Response.Error>(repository.uploadAvatar(ByteArray(1), "a.jpg", "image/jpeg"))

        assertSame(failure, result.exception)
        assertEquals("file is too large", result.message)
    }

    @Test
    fun `profile takes the full name, the login as email and the phone`() = runTest {
        assertEquals(
            Response.Success(
                AccountProfile(
                    name = "Иван Иванов",
                    email = "ivan@mail.ru",
                    phone = "+79000000000",
                    registrationDate = LocalDate(2026, 1, 1),
                ),
            ),
            repository.currentProfile(),
        )
    }

    @Test
    fun `profile takes the photo url as avatar`() = runTest {
        userResponse = SpecialistResponse.Success(user(photoUrl = "https://example.com/avatar.jpg"))

        val profile = assertIs<Response.Success<AccountProfile>>(repository.currentProfile()).value

        assertEquals("https://example.com/avatar.jpg", profile.avatarUrl)
    }

    @Test
    fun `network failure becomes a common no-connection error`() = runTest {
        userResponse = SpecialistResponse.Error.Network(NetworkIsNotAvailableException())

        val result = assertIs<Response.Error>(repository.currentProfile())

        assertEquals(ApiError.NoConnection, result.exception.appError)
    }

    @Test
    fun `api failure keeps the SDK exception`() = runTest {
        val failure = TokenIsExpired("expired")
        userResponse = SpecialistResponse.Error.General(failure)

        val result = assertIs<Response.Error>(repository.currentProfile())

        assertSame(failure, result.exception)
        assertEquals("expired", result.message)
    }

    private fun user(
        photoUrl: String = "",
        fullName: String = "Иван Иванов",
        phone: String = "+79000000000",
        company: String = "",
    ): User {
        val date = LocalDateTime(year = 2026, monthNumber = 1, dayOfMonth = 1, hour = 0, minute = 0)
        return User(
            id = 1,
            login = "ivan@mail.ru",
            userContactInformation = UserContactInformation(
                fullName = fullName,
                phoneNumber = phone,
                company = company,
                address = "",
                photoUrl = photoUrl,
            ),
            userAccountRoleInformation = UserAccountRoleInformation(
                role = UserRole.INSTALLER,
                isActivated = true,
                competencyLevel = UserCompetencyLevel.SENIOR,
            ),
            registrationDate = date,
            lastLoginDate = date,
            commercial = null,
        )
    }

    private companion object {
        const val AVATAR_URL = "https://example.com/avatars/new.jpg"
        const val NOW = 1_700_000_000_000L
    }
}
