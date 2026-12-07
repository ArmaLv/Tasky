package com.tasky.app.ui

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.tasky.app.data.model.Priority
import com.tasky.app.data.model.Task
import com.tasky.app.data.model.TaskWithProgress
import com.tasky.app.ui.components.TaskRow
import com.tasky.app.ui.theme.TaskyTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

class TaskRowTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun taskRow_showsTitle_andTogglesCheckbox() {
        var toggledTo: Boolean? = null
        val item = TaskWithProgress(
            task = Task(id = 1, listId = 1, title = "Buy milk", priority = Priority.HIGH),
            subtaskTotal = 0,
            subtaskDone = 0,
        )

        composeRule.setContent {
            TaskyTheme(dynamicColor = false) {
                TaskRow(item = item, onToggleDone = { toggledTo = it })
            }
        }

        composeRule.onNodeWithText("Buy milk").assertExists()
        composeRule.onNodeWithText("High").assertExists()

        composeRule.onNode(isToggleable()).performClick()
        assertThat(toggledTo).isTrue()
    }
}
