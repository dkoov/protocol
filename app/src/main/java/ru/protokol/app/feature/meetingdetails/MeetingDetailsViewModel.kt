package ru.protokol.app.feature.meetingdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import ru.protokol.app.navigation.MeetingDetailsRoute
import javax.inject.Inject

@HiltViewModel
class MeetingDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val meetingRepository: MeetingRepository,
    private val taskRepository: TaskRepository,
) : ViewModel() {

    private val meetingId = savedStateHandle.toRoute<MeetingDetailsRoute>().meetingId

    private data class LocalState(
        val tab: MeetingTab = MeetingTab.SUMMARY,
        val renaming: Speaker? = null,
    )

    private val local = MutableStateFlow(LocalState())

    val uiState: StateFlow<MeetingDetailsUiState> = combine(
        meetingRepository.observeMeeting(meetingId),
        taskRepository.observeTasksForMeeting(meetingId),
        local,
    ) { meeting, tasks, l ->
        MeetingDetailsUiState(
            meeting = meeting,
            tasks = tasks,
            selectedTab = l.tab,
            renamingSpeaker = l.renaming,
            isLoading = false,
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
            // TODO: отправить переименование на сервер
            meetingRepository.renameSpeaker(meetingId, speaker.id, newName.trim())
        }
    }

    fun onTaskCheckedChange(taskId: String, isDone: Boolean) {
        viewModelScope.launch { taskRepository.setDone(taskId, isDone) }
    }
}
