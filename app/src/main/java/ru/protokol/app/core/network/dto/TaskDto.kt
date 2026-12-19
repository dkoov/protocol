package ru.protokol.app.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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

/** При очистке поля отправляем JsonNull. Пропущенное поле сервер оставляет без изменений. */
@Serializable
data class TaskEditRequest(
    val title: String,
    val assignee: JsonElement,
    val dueDate: JsonElement,
)

@Serializable
data class TaskPatchRequest(
    val title: String? = null,
    val assignee: String? = null,
    val dueDate: String? = null,
    val isDone: Boolean? = null,
)
