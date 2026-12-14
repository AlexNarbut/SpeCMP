package ru.alarmtrade.specmp.feature.account.data.repository

internal fun String.withAvatarRevision(revision: Long): String =
    "$this${if ('?' in this) '&' else '?'}$AVATAR_REVISION_PARAM=$revision"

private const val AVATAR_REVISION_PARAM = "specmp_v"
