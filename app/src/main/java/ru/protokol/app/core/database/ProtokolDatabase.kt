package ru.protokol.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [MeetingEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class ProtokolDatabase : RoomDatabase() {
    abstract fun meetingDao(): MeetingDao
}
