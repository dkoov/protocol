package ru.protokol.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import javax.inject.Inject

private const val RECENT_COUNT = 3

@HiltViewModel
class HomeViewModel @Inject constructor(
    authRepository: AuthRepository,
    meetingRepository: MeetingRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        authRepository.currentUser,
        meetingRepository.observeMeetings(),
    ) { user, meetings ->
        HomeUiState(
            userName = user?.name.orEmpty(),
            recentMeetings = meetings.take(RECENT_COUNT),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}
