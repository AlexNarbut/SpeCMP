package ru.alarmtrade.specmp.feature.account.ui.presentation.screen.password

import androidx.compose.runtime.Immutable
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordChangeDraft
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordError
import ru.alarmtrade.specmp.feature.account.domain.model.PasswordField
import ru.alarmtrade.specmp.feature.account.ui.presentation.model.AccountFailure

/** [wrongCurrent] — сервер отклонил текущий пароль: ошибка у поля, пока его не изменят. */
@Immutable
internal data class PasswordState(
    val draft: PasswordChangeDraft = PasswordChangeDraft.Empty,
    val visible: Set<PasswordField> = emptySet(),
    val attempted: Boolean = false,
    val saving: Boolean = false,
    val wrongCurrent: Boolean = false,
    val failure: AccountFailure? = null,
) {
    val errors: Map<PasswordField, PasswordError> get() = if (attempted) draft.errors else emptyMap()
}
