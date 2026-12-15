package ru.alarmtrade.specmp.feature.communitymaps.data.service

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Записи заявок на сервер — по одной: сохранение черновика (полный список файлов с подписями и порядком) не должно
 * перемешаться с созданием записи файла и загрузкой фото, иначе сервер получит устаревшие подписи или порядок.
 */
internal class MapRequestWrites {
    private val mutex = Mutex()

    suspend fun <T> run(block: suspend () -> T): T = mutex.withLock { block() }
}
