package ru.protokol.app.feature.meetingdetails

import androidx.annotation.StringRes
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.ExportFormat
import ru.protokol.app.domain.model.LocalFile
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.MeetingDocument
import ru.protokol.app.domain.model.MeetingStatus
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
    /** Открыт диалог переименования встречи. */
    val isRenamingMeeting: Boolean = false,
    val isLoading: Boolean = true,
    val documents: List<MeetingDocument> = emptyList(),
    val isAddingDocument: Boolean = false,
    /** Одноразовое сообщение (ошибка загрузки документа и т. п.). */
    val message: UiMessage? = null,
    /** Открыто окно «Поделиться» с выбором формата. */
    val isShareSheetOpen: Boolean = false,
    /** Какой файл сейчас собирается на сервере. */
    val exportingFormat: ExportFormat? = null,
    /** Скачанный файл, который надо отдать в системное «Поделиться». */
    val exportedFile: LocalFile? = null,
    /** Открыт диалог «Удалить встречу?». */
    val isConfirmingDelete: Boolean = false,
    val isDeleting: Boolean = false,
    /** Встреча удалена — экран надо закрыть. */
    val isDeleted: Boolean = false,
) {
    /** Итоги пересчитываются — показываем старые с пометкой «обновляем». */
    val isResummarizing: Boolean
        get() = meeting?.status == MeetingStatus.SUMMARIZING && meeting.summary != null

    val speakersById: Map<String, Speaker> = meeting?.speakers.orEmpty().associateBy { it.id }
}
