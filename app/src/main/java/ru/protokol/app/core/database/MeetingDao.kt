package ru.protokol.app.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface MeetingDao {

    @Query("SELECT * FROM meetings ORDER BY startedAtEpochMs DESC")
    fun observeAll(): Flow<List<MeetingEntity>>

    @Query("SELECT * FROM meetings WHERE id = :id")
    fun observeById(id: String): Flow<MeetingEntity?>

    @Query("SELECT * FROM meetings WHERE id = :id")
    suspend fun getById(id: String): MeetingEntity?

    @Query("SELECT * FROM meetings")
    suspend fun getAll(): List<MeetingEntity>

    @Upsert
    suspend fun upsert(meeting: MeetingEntity)

    @Upsert
    suspend fun upsertAll(meetings: List<MeetingEntity>)

    @Query("UPDATE meetings SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE meetings SET localAudioPath = :path WHERE id = :id")
    suspend fun updateLocalAudioPath(id: String, path: String?)

    @Query("DELETE FROM meetings WHERE id NOT IN (:keepIds)")
    suspend fun deleteAllExcept(keepIds: List<String>)

    @Query("DELETE FROM meetings")
    suspend fun deleteAll()

    @Query("DELETE FROM meetings WHERE id = :id")
    suspend fun delete(id: String)
}
