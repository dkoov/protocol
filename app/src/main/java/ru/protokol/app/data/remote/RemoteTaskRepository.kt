package ru.protokol.app.data.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.core.network.ProtokolApi
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import ru.protokol.app.core.network.dto.TaskEditRequest
import ru.protokol.app.core.network.dto.TaskPatchRequest
import java.time.LocalDate
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.runApi
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Inject
import javax.inject.Singleton

private const val PAGE_SIZE = 200

/** Задачи с сервера, кэш в памяти. Отметка «выполнено» применяется сразу и откатывается при ошибке. */
@Singleton
class RemoteTaskRepository @Inject constructor(
    private val api: ProtokolApi,
) : TaskRepository {

    /** null — ещё ни разу не загружали (экран показывает загрузку). */
    private val tasks = MutableStateFlow<Map<String, Task>?>(null)

    override fun observeTasks(): Flow<List<Task>> = channelFlow {
        launch { refreshAll() }
        tasks.filterNotNull().map { it.values.sorted() }.collect { send(it) }
    }

    override fun observeTasksForMeeting(meetingId: String): Flow<List<Task>> = channelFlow {
        launch {
            runApi { api.getMeetingTasks(meetingId) }
                .onSuccess { page -> merge(page.items.map { it.toDomain() }) }
                .onFailure { tasks.update { it ?: emptyMap() } }
        }
        tasks.filterNotNull().map { map -> map.values.filter { it.meetingId == meetingId }.sorted() }
            .collect { send(it) }
    }

    override suspend fun setDone(taskId: String, isDone: Boolean): Result<Unit> {
        val before = tasks.value?.get(taskId) ?: return Result.success(Unit)
        tasks.update { it.orEmpty() + (taskId to before.copy(isDone = isDone)) }
        return runApi { api.updateTask(taskId, TaskPatchRequest(isDone = isDone)) }
            .map { dto -> tasks.update { it.orEmpty() + (taskId to dto.toDomain()) } }
            .onFailure { tasks.update { it.orEmpty() + (taskId to before) } }
    }

    override suspend fun editTask(taskId: String, title: String, assignee: String, dueDate: LocalDate?): Result<Unit> =
        runApi {
            api.editTask(
                taskId,
                TaskEditRequest(
                    title = title,
                    assignee = assignee.ifBlank { null },
                    dueDate = dueDate?.let { JsonPrimitive(it.toString()) } ?: JsonNull,
                ),
            )
        }.map { dto -> tasks.update { it.orEmpty() + (taskId to dto.toDomain()) } }

    override suspend fun refreshForMeeting(meetingId: String): Result<Unit> =
        runApi { api.getMeetingTasks(meetingId) }.map { page ->
            val fresh = page.items.map { it.toDomain() }
            // Задачи встречи заменяем целиком: удалённые сервером при пересчёте не должны остаться в кэше.
            tasks.update { current ->
                current.orEmpty().filterValues { it.meetingId != meetingId } + fresh.associateBy { it.id }
            }
        }

    override fun forgetMeeting(meetingId: String) {
        tasks.update { current -> current?.filterValues { it.meetingId != meetingId } }
    }

    override suspend fun clearLocal() {
        tasks.value = null
    }

    private suspend fun refreshAll() {
        runApi {
            val all = mutableListOf<Task>()
            var cursor: String? = null
            do {
                val page = api.getTasks(cursor = cursor, limit = PAGE_SIZE)
                all += page.items.map { it.toDomain() }
                cursor = page.nextCursor
            } while (cursor != null)
            all
        }.onSuccess { list -> tasks.value = list.associateBy { it.id } }
            .onFailure { tasks.update { it ?: emptyMap() } }
    }

    private fun merge(list: List<Task>) {
        tasks.update { current -> current.orEmpty() + list.associateBy { it.id } }
    }

    /** Активные по сроку (без срока — в конце), потом по названию. */
    private fun Collection<Task>.sorted(): List<Task> =
        sortedWith(compareBy<Task, java.time.LocalDate?>(nullsLast()) { it.dueDate }.thenBy { it.title })
}
