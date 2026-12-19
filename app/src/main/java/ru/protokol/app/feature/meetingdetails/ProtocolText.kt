package ru.protokol.app.feature.meetingdetails

import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.Task

internal data class ShareHeaders(
    val summary: String,
    val decisions: String,
    val tasks: String,
    val chooser: String,
    val topics: String,
)

internal fun protocolText(meeting: Meeting, tasks: List<Task>, headers: ShareHeaders): String = buildString {
    appendLine(meeting.title)
    appendLine()
    meeting.summary?.let { summary ->
        appendLine(headers.summary)
        appendLine(summary.overview)
        appendLine()
        appendLine(headers.decisions)
        summary.decisions.forEach { appendLine("• $it") }
        if (summary.topics.isNotEmpty()) {
            appendLine()
            appendLine(headers.topics)
            summary.topics.forEachIndexed { i, topic -> appendLine("${i + 1}. ${topic.title}. ${topic.summary}") }
        }
    }
    if (tasks.isNotEmpty()) {
        appendLine()
        appendLine(headers.tasks)
        tasks.forEach { appendLine("• ${it.title} — ${it.assignee}") }
    }
}
