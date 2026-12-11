package io.github.deskezz_exe.videostudio.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateScheduleTest {
    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1000L

    @Test
    fun checksWhenNeverCheckedOrADayPassed() {
        assertTrue(UpdateSchedule.isCheckDue(null, now))
        assertTrue(UpdateSchedule.isCheckDue(now - 24 * hour, now))
    }

    @Test
    fun skipsWithinADay() {
        assertFalse(UpdateSchedule.isCheckDue(now - 23 * hour, now))
        assertFalse(UpdateSchedule.isCheckDue(now, now))
    }

    @Test
    fun checksIfTheClockWentBack() {
        assertTrue(UpdateSchedule.isCheckDue(now + hour, now))
    }
}
