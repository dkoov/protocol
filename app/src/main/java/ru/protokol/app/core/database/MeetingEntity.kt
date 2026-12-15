package ru.protokol.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Локальный кэш карточек встреч: архив открывается без сети.
 * [localAudioPath] — файл записи, который ещё не загружен на сервер (его берёт `UploadWorker`).
 * Итоги, спикеры и расшифровка в базе не хранятся, они подгружаются при открытии встречи.
 */
@Entity(tableName = "meetings")
data class MeetingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startedAtEpochMs: Long,
    val durationSec: Int,
    val status: String,
    val localAudioPath: String?,
)
