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
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.navigation.ProcessingRoute
import javax.inject.Inject

/**
 * Следит за обработкой записи: репозиторий опрашивает сервер, экран рисует этапы и общий прогресс.
 * Общий прогресс = (номер этапа + прогресс внутри этапа) / число этапов.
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
            val meeting = meetingRepository.observeMeeting(meetingId).filterNotNull().first()
            _uiState.update { it.copy(meetingTitle = meeting.title) }
        }
        viewModelScope.launch { follow() }
    }

    private suspend fun follow() {
        val stages = ProcessingStage.entries
        meetingRepository.observeProcessing(meetingId).collect { p ->
            when (p.status) {
                MeetingStatus.READY -> {
                    _uiState.update { it.copy(currentStage = stages.size, progress = 1f) }
                    delay(400)
                    _uiState.update { it.copy(isDone = true) }
                }
                MeetingStatus.FAILED -> _uiState.update {
                    it.copy(failure = p.error.orEmpty())
                }
                else -> {
                    val stage = ProcessingStage.forStatus(p.status).ordinal
                    val overall = (stage + p.progress.coerceIn(0f, 1f)) / stages.size
                    // Прогресс не откатываем назад, даже если сервер прислал меньшее значение.
                    _uiState.update { it.copy(currentStage = stage, progress = maxOf(it.progress, overall)) }
                }
            }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(isDone = false) }
}
