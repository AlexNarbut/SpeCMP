package ru.alarmtrade.specmp.feature.account.domain.model

enum class AccountNameError { Empty, TooLong }

object AccountName {
    const val MIN_LENGTH = 2
    const val MAX_LENGTH = 100

    private val SPACES = Regex("\\s+")

    fun normalize(raw: String): String = raw.trim().replace(SPACES, " ")

    fun error(raw: String): AccountNameError? {
        val name = normalize(raw)
        return when {
            name.length < MIN_LENGTH -> AccountNameError.Empty
            name.length > MAX_LENGTH -> AccountNameError.TooLong
            else -> null
        }
    }
}
