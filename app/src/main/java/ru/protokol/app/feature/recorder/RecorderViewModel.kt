package ru.protokol.app.feature.recorder

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.protokol.app.R
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.files.LocalFiles
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.service.RecordedAudio
import ru.protokol.app.service.RecordingController
import ru.protokol.app.worker.UploadWorker
import javax.inject.Inject

private const val WAVE_BARS = 48
private const val MIN_DURATION_MS = 1_000L

/**
 * Экран записи. Сам звук пишет [ru.protokol.app.service.RecordingService], здесь — только
 * отображение и сценарий «Завершить»: остановить запись → создать встречу на сервере →
 * поставить загрузку файла в очередь → перейти на экран обработки.
 */
@HiltViewModel
class RecorderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recorder: RecordingController,
    private val meetingRepository: MeetingRepository,
    private val localFiles: LocalFiles,
    private val prefs: UserPreferencesDataSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecorderUiState(amplitudes = List(WAVE_BARS) { 0.05f }))
    val uiState: StateFlow<RecorderUiState> = _uiState.asStateFlow()

    /** Готовый файл, для которого не удалось создать встречу (нет сети) — для повтора. */
    private var pending: RecordedAudio? = null
    private var finished = false
    private val documents = mutableListOf<LocalFile>()

    init {
        viewModelScope.launch {
            var lastElapsed = -1L
            recorder.state.collect { rec ->
                _uiState.update { s ->
                    val newBar = rec.isRecording && rec.elapsedMs != lastElapsed
                    s.copy(
                        elapsedMs = if (rec.isRecording) rec.elapsedMs else s.elapsedMs,
                        isRecording = rec.isRecording,
                        isPaused = rec.isPaused,
                        amplitudes = if (newBar) (s.amplitudes + rec.amplitude.coerceAtLeast(0.05f)).takeLast(WAVE_BARS) else s.amplitudes,
                        error = if (rec.failed && !s.isFinishing) UiMessage.Res(R.string.error_recording) else s.error,
                    )
                }
                lastElapsed = rec.elapsedMs
            }
        }
    }

    fun onPermissionResult(granted: Boolean) {
        if (!granted) {
            _uiState.update { it.copy(error = UiMessage.Res(R.string.error_mic_permission)) }
            return
        }
        if (!recorder.state.value.isRecording && pending == null) {
            viewModelScope.launch { recorder.start(prefs.audioQuality.first()) }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value) }

    fun onTogglePause() {
        val rec = recorder.state.value
        if (!rec.isRecording) return
        if (rec.isPaused) recorder.resume() else recorder.pause()
    }

    fun onMark() = _uiState.update { it.copy(marks = it.marks + it.elapsedMs) }

    /** Документ к встрече можно выбрать до записи и прямо во время неё. */
    fun onDocumentPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching { localFiles.importDocument(uri) }
                .onSuccess { file ->
                    documents += file
                    _uiState.update { it.copy(documentNames = documents.map { d -> d.displayName }) }
                }
                .onFailure { e -> _uiState.update { it.copy(error = e.toUiMessage()) } }
        }
    }

    fun onFinish(defaultTitle: String) {
        if (_uiState.value.isFinishing) return
        _uiState.update { it.copy(isFinishing = true, error = null, canRetry = false) }
        viewModelScope.launch {
            val audio = pending ?: recorder.stop()
            if (audio == null || audio.durationMs < MIN_DURATION_MS) {
                _uiState.update { it.copy(isFinishing = false, error = UiMessage.Res(R.string.error_recording_too_short)) }
                return@launch
            }
            val state = _uiState.value
            meetingRepository.createMeeting(
                title = state.title.trim().ifBlank { defaultTitle },
                startedAt = audio.startedAt,
                durationSec = (audio.durationMs / 1000).toInt().coerceAtLeast(1),
                marks = state.marks,
                audioPath = audio.path,
            ).onSuccess { id ->
                pending = null
                finished = true
                // Документы отправляем до аудио: обработка начнётся, когда загрузится запись, и уже их увидит.
                val failed = documents.count { doc -> meetingRepository.addDocument(id, doc).isFailure }
                documents.clear()
                if (failed > 0) {
                    Toast.makeText(context, R.string.error_documents_upload, Toast.LENGTH_LONG).show()
                }
                UploadWorker.enqueue(context, id)
                _uiState.update { it.copy(finishedMeetingId = id) }
            }.onFailure { e ->
                pending = audio
                _uiState.update { it.copy(isFinishing = false, error = e.toUiMessage(), canRetry = true) }
            }
        }
    }

    /** Крестик: запись отменяется, файл удаляется. */
    fun onCancel() {
        finished = true
        viewModelScope.launch {
            recorder.cancel()
            pending?.let { java.io.File(it.path).delete() }
            pending = null
            documents.forEach { java.io.File(it.path).delete() }
            documents.clear()
        }
    }

    fun onNavigated() = _uiState.update { it.copy(finishedMeetingId = null) }

    override fun onCleared() {
        // Ушли с экрана системной кнопкой «назад», не завершив запись, — не оставляем микрофон включённым.
        if (!finished && recorder.state.value.isRecording) {
            @Suppress("OPT_IN_USAGE")
            kotlinx.coroutines.GlobalScope.launch { withContext(NonCancellable) { recorder.cancel() } }
        }
    }
}
