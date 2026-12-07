package com.tasky.app.ui.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class DueDateTest {

    private fun todayAt(hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun `null due date is NONE`() {
        assertThat(DueDate.state(null)).isEqualTo(DueState.NONE)
    }

    @Test
    fun `past due date is OVERDUE`() {
        val now = todayAt(12, 0)
        val past = now - 60_000
        assertThat(DueDate.state(past, now)).isEqualTo(DueState.OVERDUE)
    }

    @Test
    fun `same day future is TODAY`() {
        val now = todayAt(9, 0)
        val later = todayAt(18, 0)
        assertThat(DueDate.state(later, now)).isEqualTo(DueState.TODAY)
    }

    @Test
    fun `tomorrow is UPCOMING`() {
        val now = todayAt(9, 0)
        val tomorrow = now + 24L * 60 * 60 * 1000
        assertThat(DueDate.state(tomorrow, now)).isEqualTo(DueState.UPCOMING)
    }

    @Test
    fun `today label starts with Today`() {
        val now = todayAt(9, 0)
        val later = todayAt(18, 30)
        assertThat(DueDate.label(later, now)).startsWith("Today")
    }
}
