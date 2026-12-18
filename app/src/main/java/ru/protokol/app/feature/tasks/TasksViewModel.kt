package ru.protokol.app.feature.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.protokol.app.domain.model.Meeting
import ru.protokol.app.domain.model.Task
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Inject

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    meetingRepository: MeetingRepository,
    authRepository: AuthRepository,
) : ViewModel() {

    private val filter = MutableStateFlow(TasksFilter.ACTIVE)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeTasks(),
        meetingRepository.observeMeetings(),
        authRepository.currentUser,
        filter,
    ) { tasks, meetings, user, f ->
        val active = tasks.filterNot { it.isDone }
        val userName = user?.name.orEmpty()
        val visible = when (f) {
            TasksFilter.ACTIVE -> active
            TasksFilter.MINE -> active.filter { isAssignedTo(it, userName) }
            TasksFilter.DONE -> tasks.filter { it.isDone }
        }
        TasksUiState(
            filter = f,
            groups = groupByMeeting(visible, meetings),
            activeCount = active.size,
            hasUserName = userName.isNotBlank(),
            isLoading = false,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun onFilterChange(value: TasksFilter) {
        filter.value = value
    }

    fun onTaskCheckedChange(taskId: String, isDone: Boolean) {
        viewModelScope.launch { taskRepository.setDone(taskId, isDone) }
    }

    /** Новые встречи сверху, внутри встречи задачи по сроку (без срока — в конце). */
    private fun groupByMeeting(tasks: List<Task>, meetings: List<Meeting>): List<TaskGroup> {
        val byId = meetings.associateBy { it.id }
        return tasks.groupBy { it.meetingId }
            .map { (meetingId, items) ->
                val meeting = byId[meetingId]
                TaskGroup(
                    meetingId = meetingId,
                    meetingTitle = meeting?.title ?: items.first().meetingTitle,
                    meetingStartedAt = meeting?.startedAt,
                    tasks = items.sortedWith(compareBy(nullsLast()) { it.dueDate }),
                )
            }
            .sortedByDescending { it.meetingStartedAt }
    }

    companion object {
        /**
         * Ответственного нейросеть пишет так, как его назвали на встрече: «Олег», «Олег С.», «Олег Смирнов».
         * Сравниваем с именем из профиля:
         * - имя должно совпасть («Олег» = «Олег»);
         * - если у ответственного есть фамилия или инициал, они тоже должны совпасть: «Олег С.» и «Олег Смирнов»
         *   подходят Олегу Смирнову, а «Олег К.» и «Олег Кузнецов» — нет. Так два Олега на встрече не путаются;
         * - если назвали только имя («Олег»), отличить двух Олегов нельзя — задача видна обоим.
         */
        fun isAssignedTo(task: Task, userName: String): Boolean {
            val me = words(userName)
            val who = words(task.assignee)
            if (me.isEmpty() || who.isEmpty()) return false
            val first = who.first()
            if (first !in me) return false
            val rest = who.drop(1)
            if (rest.isEmpty()) return true
            val mySurnames = me.filter { it != first }
            return rest.all { part -> mySurnames.any { it == part || (part.length == 1 && it.startsWith(part)) } }
        }

        private fun words(text: String): List<String> =
            text.lowercase().replace('ё', 'е').split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }
    }
}
