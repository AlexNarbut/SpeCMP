package ru.alarmtrade.specmp.feature.main.data.repository

internal fun String.withoutAvatarRevision(): String = replace(AVATAR_REVISION_SUFFIX, "")

private const val AVATAR_REVISION_PARAM = "specmp_v"
private val AVATAR_REVISION_SUFFIX = Regex("[?&]$AVATAR_REVISION_PARAM=\\d+$")
