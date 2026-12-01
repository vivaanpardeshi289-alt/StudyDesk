package com.example

import com.example.data.model.ExamType
import com.example.data.model.MaterialCategory
import com.example.data.model.SubjectColor
import com.example.data.model.TaskPriority
import com.example.ui.util.buildCalendarMonthCells
import com.example.ui.util.dueCountdownLabel
import com.example.ui.util.examCountdownShort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ExampleUnitTest {

    @Test
    fun calendar_month_cells_align_to_week_grid() {
        val cells = buildCalendarMonthCells(year = 2026, monthZeroIndexed = Calendar.DECEMBER)
        assertEquals(0, cells.size % 7)
        assertEquals(31, cells.filterNotNull().size)
        assertEquals(1, cells.filterNotNull().first())
        assertEquals(31, cells.filterNotNull().last())
    }

    @Test
    fun due_countdown_labels_handle_overdue_and_upcoming() {
        val now = 1_796_132_000_000L
        val (overdueLabel, isOverdue) = dueCountdownLabel(now - TimeUnit.DAYS.toMillis(2), now)
        assertTrue(isOverdue)
        assertEquals("2 days overdue", overdueLabel)

        val (upcomingLabel, isLate) = dueCountdownLabel(now + TimeUnit.DAYS.toMillis(3), now)
        assertFalse(isLate)
        assertEquals("In 3 days", upcomingLabel)
    }

    @Test
    fun exam_countdown_and_enum_fallbacks_are_safe() {
        val now = 1_796_132_000_000L
        assertEquals("2d 4h", examCountdownShort(now + TimeUnit.HOURS.toMillis(52), now))
        assertEquals(SubjectColor.COBALT, SubjectColor.fromKey("INVALID"))
        assertEquals(MaterialCategory.NOTES, MaterialCategory.fromKey("INVALID"))
        assertEquals(TaskPriority.MEDIUM, TaskPriority.fromKey("INVALID"))
        assertEquals(ExamType.MIDTERM, ExamType.fromKey("INVALID"))
    }
}
