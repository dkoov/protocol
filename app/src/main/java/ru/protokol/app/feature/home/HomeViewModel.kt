package ru.protokol.app.feature.home

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.core.files.LocalFiles
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.service.RecordingController
import ru.protokol.app.worker.UploadWorker
import java.io.File
import java.time.LocalDateTime
import javax.inject.Inject

private const val RECENT_COUNT = 3

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    authRepository: AuthRepository,
    private val meetingRepository: MeetingRepository,
    private val localFiles: LocalFiles,
    recorder: RecordingController,
) : ViewModel() {

    private data class ImportState(
        val isImporting: Boolean = false,
        val error: UiMessage? = null,
        val meetingId: String? = null,
        /** Файл выбран, ждём «Начать обработку». */
        val pending: LocalFile? = null,
        val pendingDurationMs: Long = 0,
    )

    private val import = MutableStateFlow(ImportState())

    val uiState: StateFlow<HomeUiState> = combine(
        authRepository.currentUser,
        meetingRepository.observeMeetings(),
        import,
        recorder.state,
        recorder.session,
    ) { user, meetings, imp, rec, session ->
        HomeUiState(
            userName = user?.name.orEmpty(),
            recentMeetings = meetings.take(RECENT_COUNT),
            isImporting = imp.isImporting,
            error = imp.error,
            importedMeetingId = imp.meetingId,
            pendingImport = imp.pending?.let { PendingImport(titleOf(it), imp.pendingDurationMs) },
            isRecording = rec.isRecording,
            recordingTitle = session.title.trim(),
            recordingElapsedMs = rec.elapsedMs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /**
     * Готовая запись с телефона (диктофон, Telegram, Zoom): копируем файл к себе, узнаём длительность,
     * и спрашиваем «Начать обработку?». Минуты списываются только после подтверждения.
     */
    fun onAudioPicked(uri: Uri?) {
        if (uri == null || import.value.isImporting) return
        import.value = ImportState(isImporting = true)
        viewModelScope.launch {
            val file = runCatching { localFiles.importAudio(uri) }.getOrElse { e ->
                import.value = ImportState(error = e.toUiMessage())
                return@launch
            }
            val durationMs = localFiles.audioDurationMs(file.path)
            if (durationMs == null || durationMs < 1_000) {
                File(file.path).delete()
                import.value = ImportState(error = UiMessage.Res(R.string.error_not_audio))
                return@launch
            }
            // Короче 15 секунд речь не распознать, сервер такой файл не примет.
            if (durationMs < 15_000) {
                File(file.path).delete()
                import.value = ImportState(error = UiMessage.Res(R.string.error_import_too_short))
                return@launch
            }
            import.value = ImportState(pending = file, pendingDurationMs = durationMs)
        }
    }

    /** «Начать обработку»: создаём встречу и отдаём файл фоновой загрузке — дальше всё как после записи. */
    fun onImportConfirm() {
        val imp = import.value
        val file = imp.pending ?: return
        val durationMs = imp.pendingDurationMs
        import.value = ImportState(isImporting = true)
        viewModelScope.launch {
            meetingRepository.createMeeting(
                title = titleOf(file),
                startedAt = LocalDateTime.now().minusSeconds(durationMs / 1000),
                durationSec = (durationMs / 1000).toInt().coerceAtLeast(1),
                marks = emptyList(),
                audioPath = file.path,
            ).onSuccess { id ->
                UploadWorker.enqueue(context, id)
                import.value = ImportState(meetingId = id)
            }.onFailure { e ->
                File(file.path).delete()
                import.value = ImportState(error = e.toUiMessage())
            }
        }
    }

    /** Передумали: файл удаляем, встречу не создаём, минуты не списываются. */
    fun onImportDismiss() {
        import.value.pending?.let { File(it.path).delete() }
        import.value = ImportState()
    }

    private fun titleOf(file: LocalFile): String =
        file.displayName.substringBeforeLast('.').ifBlank { file.displayName }.take(200)

    fun onErrorShown() = import.update { it.copy(error = null) }

    fun onNavigated() = import.update { it.copy(meetingId = null) }
}
