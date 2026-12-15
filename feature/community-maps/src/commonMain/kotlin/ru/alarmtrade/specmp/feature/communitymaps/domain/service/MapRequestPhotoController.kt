package ru.alarmtrade.specmp.feature.communitymaps.domain.service

import kotlinx.coroutines.flow.Flow
import ru.alarmtrade.specmp.core.common.Response
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoFile
import ru.alarmtrade.specmp.feature.communitymaps.domain.model.MapRequestPhotoUpload

/**
 * Фото заявок в скоупе приложения: уход с формы не обрывает загрузку, загрузка с ошибкой держит байты в памяти для
 * повтора, пока жив процесс. Загрузка — запись файла (если её ещё нет), затем сам файл; записи на сервер идут по одной
 * вместе с сохранениями черновика.
 */
interface MapRequestPhotoController {
    /**
     * Загрузки заявки в порядке добавления: идущие, с ошибкой и завершённые, ещё не принятые формой. Ошибка загрузки —
     * в её статусе, поток всегда `Success`.
     */
    fun uploads(requestId: Int): Flow<Response<List<MapRequestPhotoUpload>>>

    /** Поставить в очередь; ключи загрузок — в порядке [photos]. */
    suspend fun upload(requestId: Int, photos: List<MapRequestPhotoFile>): Response<List<String>>

    /** Повторить загрузку с ошибкой. */
    fun retry(key: String)

    /** Форма приняла завершённую загрузку. */
    fun consume(key: String)

    /** Фото убрали до конца загрузки: она снимается, созданная для неё запись файла удаляется. */
    fun cancel(key: String)

    /** Удалить запись файла (с файлом) — в скоупе приложения, по очереди с остальными записями. */
    suspend fun delete(fileId: Int): Response<Unit>
}
