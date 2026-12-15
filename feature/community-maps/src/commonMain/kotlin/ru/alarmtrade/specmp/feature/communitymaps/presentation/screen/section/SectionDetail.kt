package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.section

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver

/** Что открыто справа от списка на широком окне; [NewRequest.serial] — каждая «Новая заявка» — своя форма. */
@Immutable
internal sealed interface SectionDetail {
    data class Map(val id: Int) : SectionDetail

    data class Request(val id: Int) : SectionDetail

    data class NewRequest(val serial: Int) : SectionDetail
}

internal val SectionDetail?.mapId: Int?
    get() = (this as? SectionDetail.Map)?.id

internal val SectionDetail?.requestId: Int?
    get() = (this as? SectionDetail.Request)?.id

internal val SectionDetailSaver: Saver<SectionDetail?, String> = Saver(
    save = { detail ->
        when (detail) {
            null -> ""
            is SectionDetail.Map -> "$MAP:${detail.id}"
            is SectionDetail.Request -> "$REQUEST:${detail.id}"
            is SectionDetail.NewRequest -> "$NEW:${detail.serial}"
        }
    },
    restore = { saved -> restoreDetail(saved) },
)

internal fun restoreDetail(saved: String): SectionDetail? {
    val kind = saved.substringBefore(':')
    val value = saved.substringAfter(':').toIntOrNull() ?: return null
    return when (kind) {
        MAP -> SectionDetail.Map(value)
        REQUEST -> SectionDetail.Request(value)
        NEW -> SectionDetail.NewRequest(value)
        else -> null
    }
}

private const val MAP = "map"
private const val REQUEST = "request"
private const val NEW = "new"
