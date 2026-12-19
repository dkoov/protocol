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
import ru.protokol.app.domain.model.LocalFile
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

/**
 * Что пользователь ввёл во время записи: название, метки, документы. Живёт здесь, а не в экране,
 * чтобы не пропасть, когда с экрана записи ушли (запись при этом продолжается).
 */
data class RecordingSession(
    val title: String = "",
    /** Таймкоды меток, мс. */
    val marks: List<Long> = emptyList(),
    val documents: List<LocalFile> = emptyList(),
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

    private val _session = MutableStateFlow(RecordingSession())
    val session: StateFlow<RecordingSession> = _session.asStateFlow()

    fun setTitle(title: String) = _session.update { it.copy(title = title) }

    fun addMark(atMs: Long) = _session.update { it.copy(marks = it.marks + atMs) }

    fun addDocument(file: LocalFile) = _session.update { it.copy(documents = it.documents + file) }

    /**
     * Встреча создана — запись и введённое забываем (файлы теперь у встречи).
     * После этого следующий заход на экран записи начнёт новую запись.
     */
    fun finishSession() {
        _state.value = RecordingState()
        _session.value = RecordingSession()
    }

    fun start() {
        if (_state.value.isRecording) return
        _state.value = RecordingState()
        send(RecordingService.ACTION_START)
    }

    fun pause() = send(RecordingService.ACTION_PAUSE)

    fun resume() = send(RecordingService.ACTION_RESUME)

    /** Останавливает запись и ждёт, пока сервис закроет файл. */
    suspend fun stop(): RecordedAudio? {
        if (!_state.value.isRecording) return _state.value.result
        send(RecordingService.ACTION_STOP)
        return withTimeoutOrNull(5_000) { state.first { !it.isRecording } }?.result
    }

    /** Отменяет запись: удаляет файл записи и выбранные документы. */
    suspend fun cancel() {
        val audio = stop()
        (audio?.path ?: _state.value.filePath)?.let { File(it).delete() }
        _session.value.documents.forEach { File(it.path).delete() }
        finishSession()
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
