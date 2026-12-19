package ru.protokol.app.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class TaskSourceDto {
    @SerialName("extracted") EXTRACTED,
    @SerialName("manual") MANUAL,
}

@Serializable
data class TaskDto(
    val id: String,
    val meetingId: String,
    val meetingTitle: String,
    val title: String,
    val assignee: String? = null,
    /** `YYYY-MM-DD` или null. */
    val dueDate: String? = null,
    val isDone: Boolean,
    val source: TaskSourceDto = TaskSourceDto.EXTRACTED,
    val createdAt: String,
    val doneAt: String? = null,
)

@Serializable
data class TaskPageDto(
    val items: List<TaskDto>,
    val activeCount: Int,
    val doneCount: Int,
    val nextCursor: String? = null,
)

@Serializable
data class TaskListDto(
    val items: List<TaskDto>,
)

@Serializable
data class TaskInputRequest(
    val title: String,
    val assignee: String? = null,
    val dueDate: String? = null,
)

/**
 * Частичное обновление. Поля, которые не меняем, оставляем null —
 * `explicitNulls = false` в Json не отправит их вовсе.
 */
@Serializable
data class TaskEditRequest(
    val title: String,
    val assignee: String? = null,
    /**
     * «2026-12-09» или JsonNull — срок убран. JsonElement, потому что обычный null клиент не отправляет
     * (explicitNulls = false), а серверу нужно явное `"dueDate": null`, чтобы стереть срок.
     */
    val dueDate: kotlinx.serialization.json.JsonElement,
)

@Serializable
data class TaskPatchRequest(
    val title: String? = null,
    val assignee: String? = null,
    val dueDate: String? = null,
    val isDone: Boolean? = null,
)
