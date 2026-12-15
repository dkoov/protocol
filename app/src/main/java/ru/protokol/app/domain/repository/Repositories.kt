package ru.protokol.app.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.ProcessingProgress
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.model.User
import java.time.LocalDateTime

/**
 * Контракты слоя данных. Экраны знают только эти интерфейсы, поэтому источник данных
 * (сервер или демо-данные) меняется в одном месте — `di/RepositoryModule`.
 *
 * Методы, которые ходят в сеть, возвращают [Result]: ошибка — это `ApiException`
 * (сервер ответил ошибкой) или `IOException` (нет связи).
 */
interface MeetingRepository {
    /** Все встречи, новые сверху. Сразу отдаёт локальный кэш и подтягивает свежие данные с сервера. */
    fun observeMeetings(): Flow<List<Meeting>>

    /** Встреча с итогами, спикерами и расшифровкой (когда готова). */
    fun observeMeeting(id: String): Flow<Meeting?>

    suspend fun refreshMeetings(): Result<Unit>

    /** Создаёт встречу на сервере после окончания записи; [audioPath] — локальный файл для загрузки. */
    suspend fun createMeeting(
        title: String,
        startedAt: LocalDateTime,
        durationSec: Int,
        marks: List<Long>,
        audioPath: String?,
    ): Result<String>

    /** Загружает локальный файл записи на сервер. Вызывается из `UploadWorker`. */
    suspend fun uploadAudio(id: String): Result<Unit>

    /** Ход обработки; поток завершается, когда встреча готова или упала. */
    fun observeProcessing(id: String): Flow<ProcessingProgress>

    suspend fun renameSpeaker(meetingId: String, speakerId: String, newName: String): Result<Unit>

    /** Стирает локальный кэш (выход из аккаунта). */
    suspend fun clearLocal()
}

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    fun observeTasksForMeeting(meetingId: String): Flow<List<Task>>

    suspend fun setDone(taskId: String, isDone: Boolean): Result<Unit>

    suspend fun clearLocal()
}

interface AuthRepository {
    val currentUser: Flow<User?>

    /** Есть ли сохранённая сессия. Становится false и при выходе, и когда сервер отозвал токены. */
    val isLoggedIn: Flow<Boolean>

    suspend fun login(email: String, password: String): Result<Unit>

    suspend fun register(name: String, email: String, password: String, consentGiven: Boolean): Result<Unit>

    /** Перечитывает профиль (минуты тарифа меняются после каждой записи). */
    suspend fun refreshUser(): Result<Unit>

    suspend fun logout()

    /** Удаляет аккаунт и все данные на сервере, затем выходит. */
    suspend fun deleteAccount(): Result<Unit>
}
