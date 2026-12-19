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
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.core.ui.UiMessage
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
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

    /**
     * Только что отмеченные задачи: id → «уже прячется». Сначала задача остаётся в списке зачёркнутой
     * ([LINGER_MS]), потом плавно уходит ([HIDE_MS]) — а не исчезает в момент нажатия.
     */
    private val lingering = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    private val editing = MutableStateFlow<Task?>(null)
    private val error = MutableStateFlow<UiMessage?>(null)

    val uiState: StateFlow<TasksUiState> = combine(
        taskRepository.observeTasks(),
        meetingRepository.observeMeetings(),
        authRepository.currentUser,
        filter,
        combine(lingering, editing, error) { l, e, err -> Triple(l, e, err) },
    ) { tasks, meetings, user, f, (linger, edit, err) ->
        val active = tasks.filterNot { it.isDone }
        val userName = user?.name.orEmpty()
        val visible = when (f) {
            TasksFilter.ACTIVE -> tasks.filter { !it.isDone || it.id in linger }
            TasksFilter.MINE -> tasks.filter { (!it.isDone || it.id in linger) && isAssignedTo(it, userName) }
            TasksFilter.DONE -> tasks.filter { it.isDone || it.id in linger }
        }
        TasksUiState(
            filter = f,
            groups = groupByMeeting(visible, meetings),
            activeCount = active.size,
            hasUserName = userName.isNotBlank(),
            isLoading = false,
            hidingIds = linger.filterValues { it }.keys,
            editing = edit,
            error = err,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TasksUiState())

    fun onFilterChange(value: TasksFilter) {
        lingering.value = emptyMap()
        filter.value = value
    }

    fun onTaskCheckedChange(taskId: String, isDone: Boolean) {
        lingering.update { it + (taskId to false) }
        viewModelScope.launch {
            launch {
                delay(LINGER_MS)
                lingering.update { if (taskId in it) it + (taskId to true) else it }
                delay(HIDE_MS)
                lingering.update { it - taskId }
            }
            taskRepository.setDone(taskId, isDone).onFailure { lingering.update { it - taskId } }
        }
    }

    fun onEditTask(task: Task) {
        editing.value = task
    }

    fun onEditDismiss() {
        editing.value = null
    }

    fun onEditSave(title: String, assignee: String, dueDate: java.time.LocalDate?) {
        val task = editing.value ?: return
        editing.value = null
        viewModelScope.launch {
            taskRepository.editTask(task.id, title, assignee, dueDate).onFailure { e -> error.value = e.toUiMessage() }
        }
    }

    fun onErrorShown() {
        error.value = null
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
        private const val LINGER_MS = 900L
        private const val HIDE_MS = 350L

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
