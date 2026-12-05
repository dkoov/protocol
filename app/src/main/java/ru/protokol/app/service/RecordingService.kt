package ru.protokol.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import dagger.hilt.android.AndroidEntryPoint

/**
 * Foreground-сервис записи (foregroundServiceType="microphone"). Пока пустая заготовка — нигде не запускается.
 *
 * TODO:
 *  - создать NotificationChannel (R.string.recording_channel_name) и startForeground(…, FOREGROUND_SERVICE_TYPE_MICROPHONE)
 *  - запись через AudioRecord / MediaRecorder в файл приложения (AAC/Opus), пауза/продолжение
 *  - отдавать амплитуду для волны и таймер через StateFlow (bound service или репозиторий записи)
 *  - метки (таймкоды) сохранять вместе с записью
 *  - по ACTION_STOP — остановить запись и поставить UploadWorker
 */
@AndroidEntryPoint
class RecordingService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> Unit // TODO: startForeground + начать запись
            ACTION_PAUSE -> Unit // TODO
            ACTION_RESUME -> Unit // TODO
            ACTION_STOP -> stopSelf()
        }
        return START_NOT_STICKY
    }

    companion object {
        const val ACTION_START = "ru.protokol.app.recording.START"
        const val ACTION_PAUSE = "ru.protokol.app.recording.PAUSE"
        const val ACTION_RESUME = "ru.protokol.app.recording.RESUME"
        const val ACTION_STOP = "ru.protokol.app.recording.STOP"
    }
}
