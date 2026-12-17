package ru.protokol.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ru.protokol.app.core.network.ApiException
import ru.protokol.app.domain.repository.MeetingRepository
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val MAX_ATTEMPTS = 10

/**
 * Фоновая загрузка записи на сервер. WorkManager дождётся сети, переживёт закрытие
 * приложения и перезагрузку телефона, а при сбое повторит с растущей паузой.
 */
@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val meetingRepository: MeetingRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val meetingId = inputData.getString(KEY_MEETING_ID) ?: return Result.failure()
        val result = meetingRepository.uploadAudio(meetingId)
        val error = result.exceptionOrNull()
        if (error == null) {
            // Файл на сервере — дальше следим за обработкой, чтобы сообщить о готовности.
            ProcessingWatchWorker.enqueue(applicationContext, meetingId)
            return Result.success()
        }
        val retryable = error is IOException && (error !is ApiException || error.httpCode >= 500)
        if (retryable && runAttemptCount < MAX_ATTEMPTS) return Result.retry()
        // Окончательная неудача: причину читает экран обработки, чтобы не крутиться вечно.
        val reason = (error as? ApiException)?.message ?: error.message
        return Result.failure(workDataOf(KEY_ERROR to reason))
    }

    companion object {
        const val KEY_MEETING_ID = "meeting_id"
        const val KEY_ERROR = "error"

        fun uniqueName(meetingId: String) = "upload-$meetingId"

        /** Ставит загрузку в очередь; повторный вызов для той же встречи не создаёт дубль. */
        fun enqueue(context: Context, meetingId: String) {
            val request = OneTimeWorkRequestBuilder<UploadWorker>()
                .setInputData(workDataOf(KEY_MEETING_ID to meetingId))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(uniqueName(meetingId), ExistingWorkPolicy.KEEP, request)
        }
    }
}
