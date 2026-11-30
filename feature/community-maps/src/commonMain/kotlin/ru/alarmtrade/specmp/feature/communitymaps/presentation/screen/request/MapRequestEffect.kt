package ru.alarmtrade.specmp.feature.communitymaps.presentation.screen.request

import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestField
import ru.alarmtrade.specmp.feature.communitymaps.presentation.model.CommunityMapsError

internal sealed interface MapRequestEffect {
    /** Отправка остановлена проверкой: [count] мест с ошибками, прокрутить к [first]. */
    data class Invalid(val count: Int, val first: MapRequestField) : MapRequestEffect

    data class Submitted(val id: Int) : MapRequestEffect

    data class SubmitFailed(val error: CommunityMapsError) : MapRequestEffect

    /** Заявку уже нельзя править (её отправили или модератор сменил статус) — форма стала просмотром. */
    data object NotEditable : MapRequestEffect

    data object PhotoDeleted : MapRequestEffect

    data class PhotoDeleteFailed(val error: CommunityMapsError) : MapRequestEffect

    /**
     * Добавлены не все выбранные фото: [overLimit] — сверх 8, [unreadable] — не открылись, [tooLarge] — больше 30 МБ
     * после сжатия.
     */
    data class PhotosSkipped(val overLimit: Int, val unreadable: Int, val tooLarge: Int) : MapRequestEffect
}
