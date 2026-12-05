package ru.protokol.app.feature.home

import ru.protokol.app.domain.model.Meeting

data class HomeUiState(
    val userName: String = "",
    val recentMeetings: List<Meeting> = emptyList(),
)
