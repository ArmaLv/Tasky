package com.tasky.app.ui.tasks

import com.google.common.truth.Truth.assertThat
import com.tasky.app.data.model.Priority
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskWithProgress
import org.junit.Test

class TaskComparatorTest {

    private fun item(
        id: Long,
        title: String = "t$id",
        priority: Priority = Priority.NORMAL,
        dueAt: Long? = null,
        position: Int = 0,
    ) = TaskWithProgress(
        task = Task(id = id, listId = 1, title = title, priority = priority, dueAt = dueAt, position = position),
        subtaskTotal = 0,
        subtaskDone = 0,
    )

    @Test
    fun `priority sort puts HIGH first and LOW last`() {
        val items = listOf(
            item(1, priority = Priority.LOW),
            item(2, priority = Priority.HIGH),
            item(3, priority = Priority.NORMAL),
        )
        val sorted = items.sortedWith(taskComparator(TaskSort.PRIORITY)).map { it.task.priority }
        assertThat(sorted).containsExactly(Priority.HIGH, Priority.NORMAL, Priority.LOW).inOrder()
    }

    @Test
    fun `due date sort places tasks without a date last`() {
        val items = listOf(
            item(1, dueAt = null),
            item(2, dueAt = 2000),
            item(3, dueAt = 1000),
        )
        val sorted = items.sortedWith(taskComparator(TaskSort.DUE_DATE)).map { it.task.id }
        assertThat(sorted).containsExactly(3L, 2L, 1L).inOrder()
    }

    @Test
    fun `alphabetical sort is case-insensitive`() {
        val items = listOf(item(1, title = "banana"), item(2, title = "Apple"))
        val sorted = items.sortedWith(taskComparator(TaskSort.ALPHABETICAL)).map { it.task.title }
        assertThat(sorted).containsExactly("Apple", "banana").inOrder()
    }

    @Test
    fun `manual sort respects position`() {
        val items = listOf(item(1, position = 2), item(2, position = 0), item(3, position = 1))
        val sorted = items.sortedWith(taskComparator(TaskSort.MANUAL)).map { it.task.id }
        assertThat(sorted).containsExactly(2L, 3L, 1L).inOrder()
    }
}
