package ru.alarmtrade.specmp.feature.account.domain.model

enum class PasswordField { Current, New, Repeat }

enum class PasswordError { CurrentEmpty, TooShort, SameAsCurrent, Mismatch }

data class PasswordChangeDraft(val current: String, val new: String, val repeat: String) {

    val errors: Map<PasswordField, PasswordError>
        get() = buildMap {
            if (current.isEmpty()) put(PasswordField.Current, PasswordError.CurrentEmpty)
            when {
                new.trim().length < MIN_LENGTH -> put(PasswordField.New, PasswordError.TooShort)
                current.isNotEmpty() && new.trim() == current -> put(PasswordField.New, PasswordError.SameAsCurrent)
            }
            if (repeat != new) put(PasswordField.Repeat, PasswordError.Mismatch)
        }

    val normalizedNew: String get() = new.trim()

    companion object {
        const val MIN_LENGTH = 6

        val Empty = PasswordChangeDraft(current = "", new = "", repeat = "")
    }
}
