package ru.alarmtrade.specmp.feature.account.domain.model

class WrongCurrentPasswordException(cause: Throwable) : Exception("Current password is wrong", cause)
