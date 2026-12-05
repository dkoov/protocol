package ru.protokol.app.feature.meetings

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.domain.model.Meeting

enum class MeetingsFilter(@StringRes val labelRes: Int) {
    ALL(R.string.filter_all),
    READY(R.string.filter_ready),
    PROCESSING(R.string.filter_processing),
}

enum class DateGroup(@StringRes val labelRes: Int) {
    TODAY(R.string.group_today),
    THIS_WEEK(R.string.group_this_week),
    EARLIER(R.string.group_earlier),
}

data class MeetingGroup(
    val group: DateGroup,
    val meetings: List<Meeting>,
)

data class MeetingsUiState(
    val query: String = "",
    val filter: MeetingsFilter = MeetingsFilter.ALL,
    val groups: List<MeetingGroup> = emptyList(),
    val isLoading: Boolean = true,
) {
    val isEmpty: Boolean get() = !isLoading && groups.isEmpty()
}
