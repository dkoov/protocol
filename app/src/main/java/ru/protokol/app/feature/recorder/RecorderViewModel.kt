package ru.protokol.app.feature.recorder

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.files.LocalFiles
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.service.RecordingController
import ru.protokol.app.worker.UploadWorker
import java.io.File
import javax.inject.Inject

/** Короче 15 секунд речь не распознать — сервер такую запись не примет. */
private const val MIN_DURATION_MS = 15_000L

/**
 * Экран записи. Сам звук пишет [ru.protokol.app.service.RecordingService], а название, метки и документы
 * хранит [RecordingController] — с экрана можно уйти, запись продолжится, а при возврате всё на месте.
 * Здесь — отображение и сценарий «Завершить»: остановить запись → создать встречу на сервере →
 * поставить загрузку файла в очередь → перейти на экран обработки.
 */
@HiltViewModel
class RecorderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val recorder: RecordingController,
    private val meetingRepository: MeetingRepository,
    private val localFiles: LocalFiles,
    prefs: UserPreferencesDataSource,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecorderUiState())
    val uiState: StateFlow<RecorderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            recorder.state.collect { rec ->
                _uiState.update { s ->
                    s.copy(
                        // После остановки показываем итоговую длительность, а не ноль.
                        elapsedMs = when {
                            rec.isRecording -> rec.elapsedMs
                            rec.result != null -> rec.result.durationMs
                            else -> s.elapsedMs
                        },
                        isRecording = rec.isRecording,
                        isPaused = rec.isPaused,
                        startedAt = rec.startedAt ?: s.startedAt,
                        level = rec.amplitude,
                        error = if (rec.failed && !s.isFinishing) UiMessage.Res(R.string.error_recording) else s.error,
                    )
                }
            }
        }
        viewModelScope.launch {
            recorder.session.collect { session ->
                _uiState.update {
                    it.copy(
                        title = session.title,
                        marks = session.marks,
                        documentNames = session.documents.map { d -> d.displayName },
                    )
                }
            }
        }
        viewModelScope.launch {
            prefs.transcriptionLanguage.collect { language -> _uiState.update { it.copy(language = language) } }
        }
    }

    /** Запись уже идёт (вернулись на экран) или ждёт отправки — новую не начинаем. */
    fun onPermissionResult(granted: Boolean) {
        val rec = recorder.state.value
        if (rec.isRecording || rec.result != null) return
        if (!granted) {
            _uiState.update { it.copy(error = UiMessage.Res(R.string.error_mic_permission)) }
            return
        }
        recorder.start()
    }

    fun onTitleChange(value: String) = recorder.setTitle(value)

    fun onTogglePause() {
        val rec = recorder.state.value
        if (!rec.isRecording) return
        if (rec.isPaused) recorder.resume() else recorder.pause()
    }

    fun onMark() {
        if (recorder.state.value.isRecording) recorder.addMark(recorder.state.value.elapsedMs)
    }

    /** Документ к встрече можно выбрать до записи и прямо во время неё. */
    fun onDocumentPicked(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching { localFiles.importDocument(uri) }
                .onSuccess { file -> recorder.addDocument(file) }
                .onFailure { e -> _uiState.update { it.copy(error = e.toUiMessage()) } }
        }
    }

    fun onFinish(defaultTitle: String) {
        if (_uiState.value.isFinishing) return
        // Слишком короткая запись: не останавливаем, а спрашиваем — продолжить или удалить.
        if (_uiState.value.elapsedMs < MIN_DURATION_MS) {
            _uiState.update { it.copy(showTooShort = true) }
            return
        }
        // Повтор после ошибки сети: запись уже остановлена, обработку уже подтверждали.
        if (recorder.state.value.result != null) {
            startProcessing(defaultTitle)
            return
        }
        // Сначала спрашиваем «Начать обработку?»; пока решают, запись на паузе.
        val rec = recorder.state.value
        pausedForConfirm = rec.isRecording && !rec.isPaused
        if (pausedForConfirm) recorder.pause()
        _uiState.update { it.copy(showConfirm = true) }
    }

    /** Поставили ли мы запись на паузу ради вопроса — тогда при «Продолжить запись» снимаем паузу. */
    private var pausedForConfirm = false

    /** «Начать обработку» в диалоге. */
    fun onConfirmStart(defaultTitle: String) {
        _uiState.update { it.copy(showConfirm = false) }
        pausedForConfirm = false
        startProcessing(defaultTitle)
    }

    /** «Продолжить запись»: закрываем вопрос, запись идёт дальше. */
    fun onConfirmDismiss() {
        _uiState.update { it.copy(showConfirm = false) }
        if (pausedForConfirm) recorder.resume()
        pausedForConfirm = false
    }

    /** Остановить запись → создать встречу на сервере → поставить загрузку файла в очередь. */
    private fun startProcessing(defaultTitle: String) {
        if (_uiState.value.isFinishing) return
        _uiState.update { it.copy(isFinishing = true, error = null, canRetry = false) }
        viewModelScope.launch {
            // Уже остановленная запись (встречу не создали — нет сети) отдаётся повторно.
            val audio = recorder.stop()
            if (audio == null || audio.durationMs < MIN_DURATION_MS) {
                audio?.let { File(it.path).delete() }
                recorder.finishSession()
                _uiState.update { it.copy(isFinishing = false, error = UiMessage.Res(R.string.error_recording_too_short)) }
                return@launch
            }
            val session = recorder.session.value
            meetingRepository.createMeeting(
                title = session.title.trim().ifBlank { defaultTitle },
                startedAt = audio.startedAt,
                durationSec = (audio.durationMs / 1000).toInt().coerceAtLeast(1),
                marks = session.marks,
                audioPath = audio.path,
            ).onSuccess { id ->
                recorder.finishSession()
                // Документы отправляем до аудио: обработка начнётся, когда загрузится запись, и уже их увидит.
                val failed = session.documents.count { doc -> meetingRepository.addDocument(id, doc).isFailure }
                if (failed > 0) {
                    Toast.makeText(context, R.string.error_documents_upload, Toast.LENGTH_LONG).show()
                }
                UploadWorker.enqueue(context, id)
                _uiState.update { it.copy(finishedMeetingId = id) }
            }.onFailure { e ->
                _uiState.update { it.copy(isFinishing = false, error = e.toUiMessage(), canRetry = true) }
            }
        }
    }

    /** «Отменить запись» (после подтверждения): запись останавливается, файл и документы удаляются, экран снова ждёт нажатия на микрофон. */
    fun onCancel() {
        viewModelScope.launch {
            recorder.cancel()
            // Экран остаётся открытым — возвращаем его в начальное состояние «Нажмите на микрофон».
            _uiState.update {
                it.copy(elapsedMs = 0, startedAt = null, level = 0f, error = null, canRetry = false, showTooShort = false)
            }
        }
    }

    fun onTooShortContinue() {
        _uiState.update { it.copy(showTooShort = false) }
        val rec = recorder.state.value
        if (rec.isRecording && rec.isPaused) recorder.resume()
    }

    fun onTooShortDismiss() = _uiState.update { it.copy(showTooShort = false) }

    fun onNavigated() = _uiState.update { it.copy(finishedMeetingId = null) }
}
