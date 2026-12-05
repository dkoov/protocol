package ru.protokol.app.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.model.User

interface MeetingRepository {
    /** Все встречи, новые сверху. */
    fun observeMeetings(): Flow<List<Meeting>>

    fun observeMeeting(id: String): Flow<Meeting?>

    /** Создаёт встречу после окончания записи и возвращает её id. */
    suspend fun createMeeting(title: String, durationSec: Int): String

    suspend fun updateStatus(id: String, status: MeetingStatus)

    suspend fun renameSpeaker(meetingId: String, speakerId: String, newName: String)
}

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    fun observeTasksForMeeting(meetingId: String): Flow<List<Task>>

    suspend fun setDone(taskId: String, isDone: Boolean)
}

interface AuthRepository {
    val currentUser: Flow<User?>

    suspend fun login(email: String, password: String): Result<Unit>

    suspend fun register(name: String, email: String, password: String): Result<Unit>

    suspend fun logout()
}
