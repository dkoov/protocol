package ru.protokol.app.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withTimeoutOrNull
import ru.protokol.app.domain.model.AudioQuality
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Что видит экран записи. */
data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedMs: Long = 0,
    /** Громкость 0..1 для «волны», обновляется ~10 раз в секунду. */
    val amplitude: Float = 0f,
    val startedAt: LocalDateTime? = null,
    val filePath: String? = null,
    /** Готовый файл после остановки; null, если запись не удалась. */
    val result: RecordedAudio? = null,
    val failed: Boolean = false,
)

data class RecordedAudio(
    val path: String,
    val startedAt: LocalDateTime,
    val durationMs: Long,
)

/**
 * Связь экрана записи с [RecordingService]. Экран зовёт start/pause/stop,
 * сервис пишет звук и публикует состояние сюда. Так запись переживает
 * поворот экрана и сворачивание приложения.
 */
@Singleton
class RecordingController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    fun start(quality: AudioQuality = AudioQuality.STANDARD) {
        if (_state.value.isRecording) return
        _state.value = RecordingState()
        val intent = Intent(context, RecordingService::class.java)
            .setAction(RecordingService.ACTION_START)
            .putExtra(RecordingService.EXTRA_QUALITY, quality.name)
        ContextCompat.startForegroundService(context, intent)
    }

    fun pause() = send(RecordingService.ACTION_PAUSE)

    fun resume() = send(RecordingService.ACTION_RESUME)

    /** Останавливает запись и ждёт, пока сервис закроет файл. */
    suspend fun stop(): RecordedAudio? {
        if (!_state.value.isRecording) return _state.value.result
        send(RecordingService.ACTION_STOP)
        return withTimeoutOrNull(5_000) { state.first { !it.isRecording } }?.result
    }

    /** Отменяет запись и удаляет файл (кнопка «закрыть» на экране записи). */
    suspend fun cancel() {
        val audio = stop()
        (audio?.path ?: _state.value.filePath)?.let { File(it).delete() }
        _state.value = RecordingState()
    }

    // ---- вызывается из сервиса ----

    internal fun onStarted(path: String, startedAt: LocalDateTime) =
        _state.update { RecordingState(isRecording = true, startedAt = startedAt, filePath = path) }

    internal fun onTick(elapsedMs: Long, amplitude: Float, isPaused: Boolean) =
        _state.update { it.copy(elapsedMs = elapsedMs, amplitude = amplitude, isPaused = isPaused) }

    internal fun onStopped(result: RecordedAudio?) =
        _state.update { it.copy(isRecording = false, isPaused = false, amplitude = 0f, result = result, failed = result == null) }

    private fun send(action: String) {
        val intent = Intent(context, RecordingService::class.java).setAction(action)
        if (action == RecordingService.ACTION_START) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
    }
}
