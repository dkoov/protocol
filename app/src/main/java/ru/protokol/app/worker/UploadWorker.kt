package ru.protokol.app.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ru.protokol.app.domain.repository.MeetingRepository

/**
 * Фоновая загрузка записи на сервер. Пока заготовка.
 *
 * TODO:
 *  - multipart-загрузка файла через ProtokolApi с возобновлением (chunked upload)
 *  - Constraints: NetworkType.CONNECTED; backoff при ошибках
 *  - после загрузки — опрос статуса обработки / push и обновление MeetingRepository
 */
@HiltWorker
class UploadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    @Suppress("unused") private val meetingRepository: MeetingRepository,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val meetingId = inputData.getString(KEY_MEETING_ID) ?: return Result.failure()
        // TODO: загрузить файл встречи meetingId
        return Result.success()
    }

    companion object {
        const val KEY_MEETING_ID = "meeting_id"
    }
}
