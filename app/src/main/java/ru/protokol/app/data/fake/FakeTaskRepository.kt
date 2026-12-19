package ru.protokol.app.data.fake

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Демо-задачи в памяти. */
@Singleton
class FakeTaskRepository @Inject constructor() : TaskRepository {

    private val tasks = MutableStateFlow(FakeData.tasks())

    override fun observeTasks(): Flow<List<Task>> =
        tasks.asStateFlow().map { list -> list.sortedWith(compareBy(nullsLast()) { it.dueDate }) }

    override fun observeTasksForMeeting(meetingId: String): Flow<List<Task>> =
        observeTasks().map { list -> list.filter { it.meetingId == meetingId } }

    override suspend fun setDone(taskId: String, isDone: Boolean): Result<Unit> {
        tasks.update { list -> list.map { if (it.id == taskId) it.copy(isDone = isDone) else it } }
        return Result.success(Unit)
    }

    override suspend fun editTask(taskId: String, title: String, assignee: String, dueDate: java.time.LocalDate?): Result<Unit> {
        tasks.update { list -> list.map { if (it.id == taskId) it.copy(title = title, assignee = assignee, dueDate = dueDate) else it } }
        return Result.success(Unit)
    }

    override suspend fun refreshForMeeting(meetingId: String): Result<Unit> = Result.success(Unit)

    override fun forgetMeeting(meetingId: String) {
        tasks.update { list -> list.filterNot { it.meetingId == meetingId } }
    }

    override suspend fun clearLocal() = Unit
}
