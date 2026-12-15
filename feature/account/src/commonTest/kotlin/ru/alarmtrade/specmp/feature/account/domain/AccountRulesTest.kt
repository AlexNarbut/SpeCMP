package ru.alarmtrade.specmp.feature.account.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import ru.alarmtrade.specmp.feature.account.domain.model.AccountName
import ru.alarmtrade.specmp.feature.account.domain.model.AccountNameError
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordChangeDraft
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordError
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField

class AccountRulesTest {

    @Test
    fun `name is trimmed and inner spaces collapse`() {
        assertEquals("Иван Петров", AccountName.normalize("  Иван \t  Петров "))
    }

    @Test
    fun `blank or one-letter name is empty`() {
        assertEquals(AccountNameError.Empty, AccountName.error("   "))
        assertEquals(AccountNameError.Empty, AccountName.error(" И "))
    }

    @Test
    fun `name longer than the limit is too long`() {
        assertEquals(AccountNameError.TooLong, AccountName.error("а".repeat(AccountName.MAX_LENGTH + 1)))
        assertNull(AccountName.error("а".repeat(AccountName.MAX_LENGTH)))
    }

    @Test
    fun `empty password draft reports current, new and no mismatch`() {
        assertEquals(
            mapOf(PasswordField.Current to PasswordError.CurrentEmpty, PasswordField.New to PasswordError.TooShort),
            PasswordChangeDraft.Empty.errors,
        )
    }

    @Test
    fun `new password equal to the current one is rejected`() {
        val draft = PasswordChangeDraft(current = "secret1", new = "secret1", repeat = "secret1")

        assertEquals(mapOf(PasswordField.New to PasswordError.SameAsCurrent), draft.errors)
    }

    @Test
    fun `repeat must match the new password`() {
        val draft = PasswordChangeDraft(current = "old-pass", new = "new-pass", repeat = "new-pas")

        assertEquals(mapOf(PasswordField.Repeat to PasswordError.Mismatch), draft.errors)
    }

    @Test
    fun `valid draft has no errors and keeps inner spaces`() {
        val draft = PasswordChangeDraft(current = "old pass", new = " new pass ", repeat = " new pass ")

        assertTrue(draft.errors.isEmpty())
        assertEquals("new pass", draft.normalizedNew)
    }
}
