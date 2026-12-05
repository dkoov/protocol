package ru.protokol.app.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Заготовка локального кэша встреч. TODO: сегменты, спикеры, задачи — отдельными таблицами. */
@Entity(tableName = "meetings")
data class MeetingEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startedAtEpochMs: Long,
    val durationSec: Int,
    val status: String,
    val localAudioPath: String?,
)
