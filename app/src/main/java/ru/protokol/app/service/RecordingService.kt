package ru.protokol.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.protokol.app.MainActivity
import ru.protokol.app.R
import ru.protokol.app.domain.model.AudioQuality
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import kotlin.math.sqrt

private const val CHANNEL_ID = "recording"
private const val NOTIFICATION_ID = 1001
private const val TICK_MS = 100L

/**
 * Foreground-сервис записи встречи. Пишет микрофон в AAC (.m4a, моно, 44.1 кГц, 64 кбит/с) —
 * это ~30 МБ в час, формат принимает сервер и понимает Whisper.
 * Пока идёт запись, висит уведомление: без него Android остановит запись в фоне.
 */
@AndroidEntryPoint
class RecordingService : Service() {

    @Inject lateinit var controller: RecordingController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var recorder: MediaRecorder? = null
    private var file: File? = null
    private var startedAt: LocalDateTime? = null
    private var ticker: Job? = null

    /** Учёт времени с паузами: накопленное + текущий отрезок. */
    private var accumulatedMs = 0L
    private var segmentStart = 0L
    private var paused = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(AudioQuality.of(intent.getStringExtra(EXTRA_QUALITY)))
            ACTION_PAUSE -> pause()
            ACTION_RESUME -> resume()
            ACTION_STOP -> stop()
        }
        return START_NOT_STICKY
    }

    private fun start(quality: AudioQuality) {
        if (recorder != null) return
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(paused = false),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0,
        )
        val dir = File(filesDir, "recordings").apply { mkdirs() }
        val now = LocalDateTime.now()
        val output = File(dir, "rec_${now.format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))}.m4a")
        val mr = newRecorder()
        try {
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioChannels(1)
            mr.setAudioSamplingRate(quality.sampleRate)
            mr.setAudioEncodingBitRate(quality.bitRate)
            mr.setOutputFile(output.absolutePath)
            mr.prepare()
            mr.start()
        } catch (e: Exception) { // IOException, IllegalStateException, RuntimeException от железа
            mr.release()
            output.delete()
            controller.onStopped(null)
            shutdown()
            return
        }
        recorder = mr
        file = output
        startedAt = now
        accumulatedMs = 0
        segmentStart = SystemClock.elapsedRealtime()
        paused = false
        controller.onStarted(output.absolutePath, now)
        ticker = scope.launch {
            while (isActive) {
                controller.onTick(elapsedMs(), currentAmplitude(), paused)
                delay(TICK_MS)
            }
        }
    }

    private fun pause() {
        val mr = recorder ?: return
        if (paused) return
        mr.pause()
        accumulatedMs += SystemClock.elapsedRealtime() - segmentStart
        paused = true
        updateNotification()
    }

    private fun resume() {
        val mr = recorder ?: return
        if (!paused) return
        mr.resume()
        segmentStart = SystemClock.elapsedRealtime()
        paused = false
        updateNotification()
    }

    private fun stop() {
        val mr = recorder
        val output = file
        val started = startedAt
        if (mr == null || output == null || started == null) {
            shutdown()
            return
        }
        val duration = elapsedMs()
        ticker?.cancel()
        val ok = try {
            mr.stop()
            true
        } catch (e: RuntimeException) {
            // stop() бросает исключение, если звука записано слишком мало — файл битый.
            false
        } finally {
            mr.release()
            recorder = null
        }
        if (ok) {
            controller.onStopped(RecordedAudio(output.absolutePath, started, duration))
        } else {
            output.delete()
            controller.onStopped(null)
        }
        shutdown()
    }

    private fun shutdown() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        // Система или пользователь убили сервис посреди записи — закрываем файл аккуратно.
        if (recorder != null) stop()
        scope.cancel()
        super.onDestroy()
    }

    private fun elapsedMs(): Long =
        if (paused) accumulatedMs else accumulatedMs + (SystemClock.elapsedRealtime() - segmentStart)

    /** maxAmplitude — пик с прошлого вызова, 0..32767. Корень делает тихую речь заметнее на волне. */
    private fun currentAmplitude(): Float {
        if (paused) return 0f
        val raw = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
        return sqrt(raw / 32_767f).coerceIn(0f, 1f)
    }

    @Suppress("DEPRECATION")
    private fun newRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(this) else MediaRecorder()

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, buildNotification(paused))
    }

    private fun buildNotification(paused: Boolean): android.app.Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.recording_channel_name), NotificationManager.IMPORTANCE_LOW),
            )
        }
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_mic)
            .setContentTitle(
                getString(if (paused) R.string.recording_notification_paused else R.string.recording_notification_title),
            )
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_START = "ru.protokol.app.recording.START"
        const val EXTRA_QUALITY = "quality"
        const val ACTION_PAUSE = "ru.protokol.app.recording.PAUSE"
        const val ACTION_RESUME = "ru.protokol.app.recording.RESUME"
        const val ACTION_STOP = "ru.protokol.app.recording.STOP"
    }
}
