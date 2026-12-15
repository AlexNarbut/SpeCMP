package ru.alarmtrade.specmp.feature.communitymaps.presentation.model

import org.jetbrains.compose.resources.StringResource
import ru.alarmtrade.specmp.core.localization.resources.Strings
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_draft
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_published
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_rejected
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_review
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_revision
import ru.alarmtrade.specmp.core.localization.resources.communitymaps_common_status_unknown
import ru.alarmtrade.specmp.core.ui.view.icon.CmpIcons
import ru.alarmtrade.specmp.core.ui.view.surface.CmpTagTone
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestStatus

internal val MapRequestStatus.label: StringResource
    get() = when (this) {
        MapRequestStatus.DRAFT -> Strings.string.communitymaps_common_status_draft
        MapRequestStatus.REVIEW -> Strings.string.communitymaps_common_status_review
        MapRequestStatus.REVISION -> Strings.string.communitymaps_common_status_revision
        MapRequestStatus.PUBLISHED -> Strings.string.communitymaps_common_status_published
        MapRequestStatus.REJECTED -> Strings.string.communitymaps_common_status_rejected
        MapRequestStatus.UNKNOWN -> Strings.string.communitymaps_common_status_unknown
    }

internal val MapRequestStatus.icon: CmpIcons
    get() = when (this) {
        MapRequestStatus.DRAFT -> CmpIcons.EditNote
        MapRequestStatus.REVIEW -> CmpIcons.Schedule
        MapRequestStatus.REVISION -> CmpIcons.AssignmentReturn
        MapRequestStatus.PUBLISHED -> CmpIcons.CheckCircle
        MapRequestStatus.REJECTED -> CmpIcons.Block
        MapRequestStatus.UNKNOWN -> CmpIcons.HelpOutline
    }

internal val MapRequestStatus.tone: CmpTagTone
    get() = when (this) {
        MapRequestStatus.DRAFT -> CmpTagTone.Neutral
        MapRequestStatus.REVIEW -> CmpTagTone.Brand
        MapRequestStatus.REVISION -> CmpTagTone.Warning
        MapRequestStatus.PUBLISHED -> CmpTagTone.Success
        MapRequestStatus.REJECTED -> CmpTagTone.Error
        MapRequestStatus.UNKNOWN -> CmpTagTone.Outline
    }
