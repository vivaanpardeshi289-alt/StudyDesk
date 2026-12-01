package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.SubjectColor
import com.example.ui.util.buildCalendarMonthCells
import com.example.ui.util.dueCountdownLabel
import com.example.ui.util.examCountdownShort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("StudyDeck", appName)
    }

    @Test
    fun `calendar month cells align to 7-day grid`() {
        val cells = buildCalendarMonthCells(year = 2026, monthZeroIndexed = Calendar.DECEMBER)
        assertEquals(0, cells.size % 7)
        assertEquals(31, cells.filterNotNull().size)
        assertEquals(1, cells.filterNotNull().first())
        assertEquals(31, cells.filterNotNull().last())
    }

    @Test
    fun `due countdown detects overdue and upcoming labels`() {
        val now = 1_796_132_000_000L
        val (overdueLabel, isOverdue) = dueCountdownLabel(now - TimeUnit.DAYS.toMillis(2), now)
        assertTrue(isOverdue)
        assertEquals("2 days overdue", overdueLabel)

        val (upcomingLabel, isLate) = dueCountdownLabel(now + TimeUnit.DAYS.toMillis(3), now)
        assertFalse(isLate)
        assertEquals("In 3 days", upcomingLabel)
    }

    @Test
    fun `exam countdown and color fallback stay safe`() {
        val now = 1_796_132_000_000L
        assertEquals("2d 4h", examCountdownShort(now + TimeUnit.HOURS.toMillis(52), now))
        assertEquals(SubjectColor.COBALT, SubjectColor.fromKey("UNKNOWN_COLOR"))
    }
}
