package ru.alarmtrade.specmp.mountpassport

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.testing.FakeAccountRepository
import ru.alarmtrade.specmp.feature.mountpassport.domain.model.PassportInstaller

class AppPassportInstallerRepositoryTest {

    @Test
    fun nameAndPhoneFromProfile() = runTest {
        val repository = AppPassportInstallerRepository(
            FakeAccountRepository(
                Response.Success(AccountProfile("Алексей Смирнов", "a@b.ru", phone = "+7 912 345-67-89")),
            ),
        )

        assertEquals(
            PassportInstaller(name = "Алексей Смирнов", contact = "+7 912 345-67-89"),
            assertIs<Response.Success<PassportInstaller>>(repository.installer()).value,
        )
    }

    @Test
    fun withoutPhoneContactIsEmail() = runTest {
        val repository =
            AppPassportInstallerRepository(FakeAccountRepository(Response.Success(AccountProfile("Алексей", "a@b.ru"))))

        assertEquals("a@b.ru", assertIs<Response.Success<PassportInstaller>>(repository.installer()).value.contact)
    }

    @Test
    fun slowProfileIsError() = runTest {
        val account = FakeAccountRepository().apply { profileGate = CompletableDeferred() }
        val repository = AppPassportInstallerRepository(account)

        assertIs<Response.Error>(repository.installer())
    }
}
