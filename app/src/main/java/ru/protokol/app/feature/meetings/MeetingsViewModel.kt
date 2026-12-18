package ru.protokol.app.feature.meetings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingStatus
import ru.protokol.app.domain.repository.MeetingRepository
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class MeetingsViewModel @Inject constructor(
    private val meetingRepository: MeetingRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(MeetingsFilter.ALL)

    val uiState: StateFlow<MeetingsUiState> = combine(
        meetingRepository.observeMeetings(),
        query,
        filter,
    ) { meetings, q, f ->
        val filtered = meetings
            .filter { it.matches(q) }
            .filter { it.matches(f) }
        MeetingsUiState(
            query = q,
            filter = f,
            groups = groupByDate(filtered),
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MeetingsUiState())

    init {
        // Пока какая-то встреча обрабатывается, раз в несколько секунд обновляем список — шкала движется сама.
        viewModelScope.launch {
            while (true) {
                delay(POLL_MS)
                if (uiState.value.groups.any { g -> g.meetings.any { it.status.isProcessing } }) {
                    meetingRepository.refreshMeetings()
                }
            }
        }
    }

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onFilterChange(value: MeetingsFilter) {
        filter.value = value
    }

    private fun Meeting.matches(q: String): Boolean =
        q.isBlank() || title.contains(q.trim(), ignoreCase = true)

    private fun Meeting.matches(f: MeetingsFilter): Boolean = when (f) {
        MeetingsFilter.ALL -> true
        MeetingsFilter.READY -> status == MeetingStatus.READY
        MeetingsFilter.PROCESSING -> status.isProcessing
    }

    private companion object {
        const val POLL_MS = 4_000L
    }

    private fun groupByDate(meetings: List<Meeting>): List<MeetingGroup> {
        val today = LocalDate.now()
        val weekAgo = today.minusDays(7)
        return meetings
            .groupBy { meeting ->
                val date = meeting.startedAt.toLocalDate()
                when {
                    date == today -> DateGroup.TODAY
                    date.isAfter(weekAgo) -> DateGroup.THIS_WEEK
                    else -> DateGroup.EARLIER
                }
            }
            .toSortedMap()
            .map { (group, items) -> MeetingGroup(group, items) }
    }
}
