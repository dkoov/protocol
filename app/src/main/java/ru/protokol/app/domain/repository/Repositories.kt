package ru.protokol.app.domain.repository

import kotlinx.coroutines.flow.Flow
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.Payment
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.LoginProviders
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.ProcessingProgress
import ru.protokol.app.domain.model.RegisterOutcome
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

    /** Переименовать встречу (по умолчанию она называется «Новая встреча» или по имени файла). */
    suspend fun renameMeeting(meetingId: String, title: String): Result<Unit>

    /** Однократная проверка статуса — для фонового уведомления о готовности. */
    suspend fun fetchProcessing(id: String): Result<ProcessingProgress>

    // ---- документы к встрече ----

    fun observeDocuments(meetingId: String): Flow<List<MeetingDocument>>

    suspend fun addDocument(meetingId: String, file: LocalFile): Result<Unit>

    suspend fun deleteDocument(meetingId: String, documentId: String): Result<Unit>

    /** Пересчитать итоги с учётом документов. Ход — через [observeProcessing]. */
    suspend fun resummarize(meetingId: String): Result<Unit>

    /** Скачивает протокол файлом во временную папку — дальше его можно отправить через «Поделиться». */
    suspend fun exportProtocol(meetingId: String, format: ExportFormat, withTranscript: Boolean): Result<LocalFile>

    /** Удаляет встречу на сервере вместе с расшифровкой, итогами, задачами и документами. */
    suspend fun deleteMeeting(meetingId: String): Result<Unit>

    /**
     * Останавливает обработку и удаляет встречу. Минуты списываются только за речь, которую ИИ уже
     * распознал. Возвращает, сколько минут списано.
     */
    suspend fun cancelProcessing(meetingId: String): Result<Int>

    /** Стирает локальный кэш (выход из аккаунта). */
    suspend fun clearLocal()
}

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>

    fun observeTasksForMeeting(meetingId: String): Flow<List<Task>>

    suspend fun setDone(taskId: String, isDone: Boolean): Result<Unit>

    /** Изменить текст, ответственного и срок задачи. [dueDate] = null — срок убран. */
    suspend fun editTask(taskId: String, title: String, assignee: String, dueDate: java.time.LocalDate?): Result<Unit>

    /** Перечитать задачи встречи с сервера (после пересчёта итогов они меняются). */
    suspend fun refreshForMeeting(meetingId: String): Result<Unit>

    /** Убрать из кэша задачи удалённой встречи (сервер удаляет их вместе со встречей). */
    fun forgetMeeting(meetingId: String)

    suspend fun clearLocal()
}

interface AuthRepository {
    val currentUser: Flow<User?>

    /** Есть ли сохранённая сессия. Становится false и при выходе, и когда сервер отозвал токены. */
    val isLoggedIn: Flow<Boolean>

    suspend fun login(email: String, password: String): Result<Unit>

    suspend fun register(
        name: String,
        email: String,
        password: String,
        consentGiven: Boolean,
        termsAccepted: Boolean,
    ): Result<RegisterOutcome>

    /** Код из письма после регистрации. При успехе — сразу вход. */
    suspend fun verifyEmail(email: String, code: String): Result<Unit>

    suspend fun resendCode(email: String): Result<Unit>

    suspend fun forgotPassword(email: String): Result<Unit>

    /** Новый пароль по коду из письма. При успехе — сразу вход. */
    suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit>

    suspend fun loginProviders(): Result<LoginProviders>

    /** Адрес, который открывается в браузере для входа через Яндекс ID (`yandex`). */
    fun externalLoginUrl(provider: String): String

    /** Завершить вход через Яндекс одноразовым кодом из ссылки protokol://auth?code=…. */
    suspend fun completeExternalLogin(code: String): Result<Unit>

    /** Перечитывает профиль (минуты тарифа меняются после каждой записи). */
    suspend fun refreshUser(): Result<Unit>

    /** Сменить имя в профиле. */
    suspend fun updateName(name: String): Result<Unit>

    /** Сменить почту. true — на новый адрес ушёл код, нужен [confirmEmailChange]; false — почта уже сменилась. */
    suspend fun changeEmail(email: String): Result<Boolean>

    suspend fun confirmEmailChange(code: String): Result<Unit>

    suspend fun logout()

    /** Удаляет аккаунт и все данные на сервере, затем выходит. */
    suspend fun deleteAccount(): Result<Unit>
}

/** Тарифы и оплата. Сама оплата идёт в браузере, приложение потом спрашивает статус. */
interface BillingRepository {
    suspend fun catalog(): Result<BillingCatalog>

    /** Создаёт платёж; в ответе — ссылка на страницу оплаты. */
    suspend fun startPayment(productId: String): Result<Payment>

    suspend fun payment(paymentId: String): Result<Payment>
}
