package ru.protokol.app.feature.recorder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import ru.protokol.app.domain.repository.MeetingRepository
import javax.inject.Inject
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private const val TICK_MS = 100L
private const val WAVE_BARS = 48

/**
 * Фейковая запись: таймер и «волна» генерируются в ViewModel.
 * TODO: управлять RecordingService (start/pause/resume/stop) и брать таймер/амплитуду из него.
 */
@HiltViewModel
class RecorderViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecorderUiState(amplitudes = List(WAVE_BARS) { 0.05f }))
    val uiState: StateFlow<RecorderUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            var t = 0.0
            while (isActive) {
                delay(TICK_MS)
                if (_uiState.value.isPaused || _uiState.value.isFinishing) continue
                t += 0.35
                val amp = (0.15f + abs(sin(t)).toFloat() * 0.5f + Random.nextFloat() * 0.35f).coerceIn(0.05f, 1f)
                _uiState.update { s ->
                    s.copy(
                        elapsedMs = s.elapsedMs + TICK_MS,
                        amplitudes = (s.amplitudes + amp).takeLast(WAVE_BARS),
                    )
                }
            }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value) }

    fun onTogglePause() = _uiState.update { it.copy(isPaused = !it.isPaused) }

    fun onMark() = _uiState.update { it.copy(marks = it.marks + it.elapsedMs) }

    fun onFinish(defaultTitle: String) {
        if (_uiState.value.isFinishing) return
        _uiState.update { it.copy(isFinishing = true) }
        viewModelScope.launch {
            val state = _uiState.value
            val id = meetingRepository.createMeeting(
                title = state.title.trim().ifBlank { defaultTitle },
                durationSec = state.elapsedSec.toInt().coerceAtLeast(1),
            )
            // TODO: поставить UploadWorker с id встречи и путём к файлу
            _uiState.update { it.copy(finishedMeetingId = id) }
        }
    }

    fun onNavigated() = _uiState.update { it.copy(finishedMeetingId = null) }
}
