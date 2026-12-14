package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.account

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.core.common.phone.PhoneNumbers
import ru.alarmtrade.specmp.core.ui.lce.LCEState
import ru.alarmtrade.specmp.feature.account.domain.model.AccountName
import ru.alarmtrade.specmp.feature.account.domain.model.AccountNameError
import ru.alarmtrade.specmp.feature.account.domain.model.AccountProfile
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

@Immutable
internal data class AccountState(
    val profile: LCEState<AccountProfile, AccountFailure> = LCEState.Loading,
    val edit: AccountEdit? = null,
    val delete: AccountDelete? = null,
)

internal enum class AccountField { Name, Phone }

internal enum class AccountEditError { NameEmpty, NameTooLong, Phone }

/** [value] телефона — цифры с кодом страны (`PhoneNumbers`), имени — как ввёл пользователь. */
@Immutable
internal data class AccountEdit(
    val field: AccountField,
    val original: String,
    val value: String,
    val attempted: Boolean = false,
    val saving: Boolean = false,
    val failure: AccountFailure? = null,
) {
    val changed: Boolean
        get() = when (this.field) {
            AccountField.Name -> AccountName.normalize(value) != original
            AccountField.Phone -> value != original
        }

    val error: AccountEditError?
        get() = when (this.field) {
            AccountField.Name -> when (AccountName.error(value)) {
                AccountNameError.Empty -> AccountEditError.NameEmpty
                AccountNameError.TooLong -> AccountEditError.NameTooLong
                null -> null
            }

            AccountField.Phone -> if (PhoneNumbers.isValid(value)) null else AccountEditError.Phone
        }

    val shownError: AccountEditError? get() = if (attempted) error else null
}

@Immutable
internal data class AccountDelete(
    val agreed: Boolean = false,
    val deleting: Boolean = false,
    val failure: AccountFailure? = null,
)
