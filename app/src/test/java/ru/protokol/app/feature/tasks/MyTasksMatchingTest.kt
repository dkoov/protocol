package ru.protokol.app.feature.tasks

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.protokol.app.domain.model.Task

/** Фильтр «Мои»: два Олега на встрече не должны путаться, если назвали фамилию или инициал. */
class MyTasksMatchingTest {

    private fun task(assignee: String) = Task("t", "m", "Встреча", "Задача", assignee, null, false)

    private fun mine(assignee: String, user: String = "Олег Смирнов") =
        TasksViewModel.isAssignedTo(task(assignee), user)

    @Test
    fun sameNameWithMatchingSurnameOrInitial() {
        assertTrue(mine("Олег"))
        assertTrue(mine("олег с."))
        assertTrue(mine("Олег Смирнов"))
        assertTrue(mine("Смирнов"))
        assertTrue(mine("Олег С.", user = "Смирнов Олег"))
    }

    @Test
    fun otherOlegIsNotMine() {
        assertFalse(mine("Олег К."))
        assertFalse(mine("Олег Кузнецов"))
        assertFalse(mine("Анна С."))
        assertFalse(mine(""))
        assertFalse(mine("Олег", user = ""))
    }
}
