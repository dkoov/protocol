package ru.protokol.app.feature.processing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.navigation.ProcessingRoute
import javax.inject.Inject

private const val STEPS_PER_STAGE = 20
private const val STEP_MS = 70L

/**
 * Фейковая обработка: этапы проходят по таймеру, статус встречи обновляется в репозитории.
 * TODO: подписаться на реальный статус обработки с сервера (polling / WebSocket / push).
 */
@HiltViewModel
class ProcessingViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val meetingRepository: MeetingRepository,
) : ViewModel() {

    val meetingId: String = savedStateHandle.toRoute<ProcessingRoute>().meetingId

    private val _uiState = MutableStateFlow(ProcessingUiState())
    val uiState: StateFlow<ProcessingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val meeting = meetingRepository.observeMeeting(meetingId).first()
            _uiState.update { it.copy(meetingTitle = meeting?.title.orEmpty()) }
            runFakeProcessing()
        }
    }

    private suspend fun runFakeProcessing() {
        val stages = ProcessingStage.entries
        val totalSteps = stages.size * STEPS_PER_STAGE
        stages.forEachIndexed { index, stage ->
            meetingRepository.updateStatus(meetingId, stage.status)
            _uiState.update { it.copy(currentStage = index) }
            repeat(STEPS_PER_STAGE) { step ->
                delay(STEP_MS)
                val done = index * STEPS_PER_STAGE + step + 1
                _uiState.update { it.copy(progress = done.toFloat() / totalSteps) }
            }
        }
        meetingRepository.updateStatus(meetingId, MeetingStatus.READY)
        _uiState.update { it.copy(currentStage = stages.size, progress = 1f) }
        delay(400)
        _uiState.update { it.copy(isDone = true) }
    }

    fun onNavigated() = _uiState.update { it.copy(isDone = false) }
}
