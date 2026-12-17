package ru.protokol.app.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.hilt.work.HiltWorker
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import ru.protokol.app.MainActivity
import ru.protokol.app.R
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import java.util.concurrent.TimeUnit

private const val CHANNEL_ID = "processing"
private const val MAX_ATTEMPTS = 60 // с линейной паузой 15, 30, 45… секунд — это несколько часов ожидания

/**
 * Следит за обработкой встречи в фоне и показывает уведомление, когда итоги готовы или обработка упала.
 * Пуш-сервера у нас нет, поэтому проверяем статус сами: WorkManager перезапускает задачу,
 * пока встреча обрабатывается. Если приложение открыто, уведомление не нужно — экран и так всё покажет.
 */
@HiltWorker
class ProcessingWatchWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val meetingRepository: MeetingRepository,
    private val prefs: UserPreferencesDataSource,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val meetingId = inputData.getString(KEY_MEETING_ID) ?: return Result.failure()
        val progress = meetingRepository.fetchProcessing(meetingId).getOrNull()
            ?: return if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()

        return when (progress.status) {
            MeetingStatus.READY -> {
                val title = meetingRepository.observeMeeting(meetingId).first()?.title.orEmpty()
                notify(meetingId, applicationContext.getString(R.string.notify_ready_title),
                    applicationContext.getString(R.string.notify_ready_text, title))
                Result.success()
            }
            MeetingStatus.FAILED -> {
                notify(meetingId, applicationContext.getString(R.string.notify_failed_title), progress.error.orEmpty())
                Result.success()
            }
            else -> if (runAttemptCount < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
    }

    private suspend fun notify(meetingId: String, title: String, text: String) {
        val inForeground = withContext(Dispatchers.Main) {
            ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }
        val manager = NotificationManagerCompat.from(applicationContext)
        if (inForeground || !manager.areNotificationsEnabled() || !prefs.notifyWhenReady.first()) return

        val system = applicationContext.getSystemService(NotificationManager::class.java)
        if (system.getNotificationChannel(CHANNEL_ID) == null) {
            system.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    applicationContext.getString(R.string.processing_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }
        val open = PendingIntent.getActivity(
            applicationContext,
            meetingId.hashCode(),
            Intent(applicationContext, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_MEETING_ID, meetingId)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mic)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            manager.notify(meetingId.hashCode(), notification)
        } catch (e: SecurityException) {
            // Разрешение на уведомления отозвали между проверкой и показом — просто пропускаем.
        }
    }

    companion object {
        const val KEY_MEETING_ID = "meeting_id"

        fun enqueue(context: Context, meetingId: String) {
            val request = OneTimeWorkRequestBuilder<ProcessingWatchWorker>()
                .setInputData(workDataOf(KEY_MEETING_ID to meetingId))
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .setInitialDelay(15, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("watch-$meetingId", ExistingWorkPolicy.REPLACE, request)
        }
    }
}
