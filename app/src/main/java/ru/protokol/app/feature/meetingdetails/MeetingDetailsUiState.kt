package ru.protokol.app.feature.meetingdetails

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.Speaker
import ru.protokol.app.domain.model.Task

enum class MeetingTab(@StringRes val labelRes: Int) {
    SUMMARY(R.string.tab_summary),
    TRANSCRIPT(R.string.tab_transcript),
    TASKS(R.string.tab_tasks),
}

data class MeetingDetailsUiState(
    val meeting: Meeting? = null,
    val tasks: List<Task> = emptyList(),
    val selectedTab: MeetingTab = MeetingTab.SUMMARY,
    /** Спикер, для которого открыт диалог переименования. */
    val renamingSpeaker: Speaker? = null,
    val isLoading: Boolean = true,
) {
    val speakersById: Map<String, Speaker> = meeting?.speakers.orEmpty().associateBy { it.id }
}
