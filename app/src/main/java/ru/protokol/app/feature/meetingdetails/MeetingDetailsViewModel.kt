package ru.protokol.app.feature.meetingdetails

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.core.files.LocalFiles
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import ru.protokol.app.navigation.MeetingDetailsRoute
import ru.protokol.app.worker.ProcessingWatchWorker
import javax.inject.Inject

@HiltViewModel
class MeetingDetailsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val meetingRepository: MeetingRepository,
    private val taskRepository: TaskRepository,
    private val localFiles: LocalFiles,
) : ViewModel() {

    private val meetingId = savedStateHandle.toRoute<MeetingDetailsRoute>().meetingId

    private data class LocalState(
        val tab: MeetingTab = MeetingTab.SUMMARY,
        val renaming: Speaker? = null,
        val renamingMeeting: Boolean = false,
        val addingDocument: Boolean = false,
        val message: UiMessage? = null,
        val shareSheet: Boolean = false,
        val exporting: ExportFormat? = null,
        val exported: LocalFile? = null,
        val confirmingDelete: Boolean = false,
        val deleting: Boolean = false,
        val deleted: Boolean = false,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<MeetingDetailsUiState> = combine(
        meetingRepository.observeMeeting(meetingId),
        taskRepository.observeTasksForMeeting(meetingId),
        meetingRepository.observeDocuments(meetingId),
        local,
    ) { meeting, tasks, documents, l ->
        MeetingDetailsUiState(
            meeting = meeting,
            tasks = tasks,
            selectedTab = l.tab,
            renamingSpeaker = l.renaming,
            isRenamingMeeting = l.renamingMeeting,
            isLoading = false,
            documents = documents,
            isAddingDocument = l.addingDocument,
            message = l.message,
            isShareSheetOpen = l.shareSheet,
            exportingFormat = l.exporting,
            exportedFile = l.exported,
            isConfirmingDelete = l.confirmingDelete,
            isDeleting = l.deleting,
            isDeleted = l.deleted,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MeetingDetailsUiState())

    fun onTabSelect(tab: MeetingTab) = local.update { it.copy(tab = tab) }

    fun onSpeakerClick(speaker: Speaker) = local.update { it.copy(renaming = speaker) }

    fun onRenameDismiss() = local.update { it.copy(renaming = null) }

    fun onRenameConfirm(newName: String) {
        val speaker = local.value.renaming ?: return
        local.update { it.copy(renaming = null) }
        if (newName.isBlank() || newName == speaker.name) return
        viewModelScope.launch {
            meetingRepository.renameSpeaker(meetingId, speaker.id, newName.trim())
                .onFailure { e -> local.update { it.copy(message = e.toUiMessage()) } }
        }
    }

    fun onRenameMeetingClick() = local.update { it.copy(renamingMeeting = true) }

    fun onRenameMeetingDismiss() = local.update { it.copy(renamingMeeting = false) }

    fun onRenameMeetingConfirm(title: String) {
        local.update { it.copy(renamingMeeting = false) }
        val clean = title.trim().take(200)
        if (clean.isBlank() || clean == uiState.value.meeting?.title) return
        viewModelScope.launch {
            meetingRepository.renameMeeting(meetingId, clean)
                .onFailure { e -> local.update { it.copy(message = e.toUiMessage()) } }
        }
    }

    fun onEditTask(taskId: String, title: String, assignee: String, dueDate: java.time.LocalDate?) {
        viewModelScope.launch {
            taskRepository.editTask(taskId, title, assignee, dueDate)
                .onFailure { e -> local.update { it.copy(message = e.toUiMessage()) } }
        }
    }

    fun onTaskCheckedChange(taskId: String, isDone: Boolean) {
        viewModelScope.launch { taskRepository.setDone(taskId, isDone) }
    }

    fun onDocumentPicked(uri: Uri?) {
        if (uri == null) return
        local.update { it.copy(addingDocument = true) }
        viewModelScope.launch {
            val result = runCatching { localFiles.importDocument(uri) }
                .mapCatching { file -> meetingRepository.addDocument(meetingId, file).getOrThrow() }
            local.update {
                it.copy(addingDocument = false, message = result.exceptionOrNull()?.toUiMessage())
            }
        }
    }

    fun onDocumentRemove(documentId: String) {
        viewModelScope.launch {
            meetingRepository.deleteDocument(meetingId, documentId)
                .onFailure { e -> local.update { it.copy(message = e.toUiMessage()) } }
        }
    }

    /** Пересчёт итогов: сервер заново читает расшифровку вместе с документами. */
    fun onResummarize() {
        viewModelScope.launch {
            meetingRepository.resummarize(meetingId)
                .onSuccess {
                    ProcessingWatchWorker.enqueue(context, meetingId)
                    meetingRepository.observeProcessing(meetingId).collect { }
                    taskRepository.refreshForMeeting(meetingId)
                }
                .onFailure { e -> local.update { it.copy(message = e.toUiMessage()) } }
        }
    }

    fun onMessageShown() = local.update { it.copy(message = null) }

    fun onShareClick() = local.update { it.copy(shareSheet = true) }

    fun onShareDismiss() = local.update { it.copy(shareSheet = false) }

    /** Скачивает протокол файлом; когда файл готов, экран откроет системное «Поделиться». */
    fun onExport(format: ExportFormat, withTranscript: Boolean) {
        if (local.value.exporting != null) return
        local.update { it.copy(exporting = format) }
        viewModelScope.launch {
            meetingRepository.exportProtocol(meetingId, format, withTranscript)
                .onSuccess { file -> local.update { it.copy(exporting = null, shareSheet = false, exported = file) } }
                .onFailure { e -> local.update { it.copy(exporting = null, message = e.toUiMessage()) } }
        }
    }

    fun onExportShared() = local.update { it.copy(exported = null) }

    fun onDeleteClick() = local.update { it.copy(confirmingDelete = true) }

    fun onDeleteDismiss() = local.update { it.copy(confirmingDelete = false) }

    /** Удаление после подтверждения. Когда готово, экран закрывается сам. */
    fun onDeleteConfirm() {
        if (local.value.deleting) return
        local.update { it.copy(confirmingDelete = false, deleting = true) }
        viewModelScope.launch {
            meetingRepository.deleteMeeting(meetingId)
                .onSuccess {
                    taskRepository.forgetMeeting(meetingId)
                    local.update { it.copy(deleting = false, deleted = true) }
                }
                .onFailure { e -> local.update { it.copy(deleting = false, message = e.toUiMessage()) } }
        }
    }
}
