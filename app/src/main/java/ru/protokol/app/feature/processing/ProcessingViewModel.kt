package ru.protokol.app.feature.processing

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.navigation.ProcessingRoute
import ru.protokol.app.worker.UploadWorker
import javax.inject.Inject

/**
 * Следит за обработкой записи: репозиторий опрашивает сервер, экран рисует этапы и общий прогресс.
 * Общий прогресс = (номер этапа + прогресс внутри этапа) / число этапов.
 */
@HiltViewModel
class ProcessingViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
    private val meetingRepository: MeetingRepository,
) : ViewModel() {

    val meetingId: String = savedStateHandle.toRoute<ProcessingRoute>().meetingId

    private val _uiState = MutableStateFlow(ProcessingUiState())
    val uiState: StateFlow<ProcessingUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val meeting = meetingRepository.observeMeeting(meetingId).filterNotNull().first()
            _uiState.update { it.copy(meetingTitle = meeting.title, durationSec = meeting.durationSec) }
        }
        viewModelScope.launch { follow() }
        // Файл не загрузился окончательно (например, формат не принят) — сервер об этом не знает,
        // встреча так и висит в «загрузке». Причину берём у WorkManager.
        viewModelScope.launch {
            WorkManager.getInstance(context)
                .getWorkInfosForUniqueWorkFlow(UploadWorker.uniqueName(meetingId))
                .collect { infos ->
                    val failed = infos.firstOrNull { it.state == WorkInfo.State.FAILED } ?: return@collect
                    val reason = failed.outputData.getString(UploadWorker.KEY_ERROR).orEmpty()
                    _uiState.update { it.copy(failure = reason) }
                }
        }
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
                    it.copy(failure = p.error.orEmpty(), minutesRefunded = p.minutesRefunded)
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

    /** «Удалить запись» на экране ошибки: встреча удаляется с сервера и с телефона. */
    fun onDelete() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            meetingRepository.deleteMeeting(meetingId)
                .onSuccess { _uiState.update { it.copy(isDeleting = false, isDeleted = true) } }
                .onFailure { e -> _uiState.update { it.copy(isDeleting = false, error = e.toUiMessage()) } }
        }
    }

    /**
     * «Остановить обработку»: снимаем загрузку файла, если она ещё идёт, и просим сервер остановить
     * обработку. Сервер удалит встречу и спишет минуты только за уже распознанную речь.
     */
    fun onCancelProcessing() {
        if (_uiState.value.isCancelling) return
        _uiState.update { it.copy(isCancelling = true) }
        WorkManager.getInstance(context).cancelUniqueWork(UploadWorker.uniqueName(meetingId))
        viewModelScope.launch {
            meetingRepository.cancelProcessing(meetingId)
                .onSuccess { charged ->
                    val text = if (charged > 0) {
                        context.getString(R.string.processing_stopped_charged, charged)
                    } else {
                        context.getString(R.string.processing_stopped_free)
                    }
                    Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                    _uiState.update { it.copy(isCancelling = false, isDeleted = true) }
                }
                .onFailure { e -> _uiState.update { it.copy(isCancelling = false, error = e.toUiMessage()) } }
        }
    }

    fun onErrorShown() = _uiState.update { it.copy(error = null) }
}
