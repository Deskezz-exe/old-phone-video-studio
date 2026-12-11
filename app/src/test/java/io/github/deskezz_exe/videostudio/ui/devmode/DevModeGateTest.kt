package io.github.deskezz_exe.videostudio.ui.devmode

import io.github.deskezz_exe.videostudio.ui.devmode.DevModeGate.Feedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DevModeGateTest {

    private fun tapTimes(times: Int): List<DevModeGate.TapResult> {
        var taps = 0
        var unlocked = false
        return List(times) {
            DevModeGate.onVersionTap(taps, unlocked).also {
                taps = it.taps
                unlocked = it.unlocked
            }
        }
    }

    @Test
    fun firstTapsAreSilent() {
        val results = tapTimes(2)
        results.forEach {
            assertFalse(it.unlocked)
            assertEquals(Feedback.None, it.feedback)
        }
    }

    @Test
    fun countdownStartsWhenFourTapsAreLeft() {
        val feedback = tapTimes(6).map { it.feedback }
        assertEquals(
            listOf(
                Feedback.None,
                Feedback.None,
                Feedback.TapsLeft(4),
                Feedback.TapsLeft(3),
                Feedback.TapsLeft(2),
                Feedback.TapsLeft(1),
            ),
            feedback,
        )
    }

    @Test
    fun seventhTapUnlocks() {
        val last = tapTimes(DevModeGate.TAPS_TO_UNLOCK).last()
        assertTrue(last.unlocked)
        assertEquals(Feedback.Unlocked, last.feedback)
    }

    @Test
    fun tapsAfterUnlockKeepItUnlocked() {
        val result = DevModeGate.onVersionTap(tapsSoFar = DevModeGate.TAPS_TO_UNLOCK, unlocked = true)
        assertTrue(result.unlocked)
        assertEquals(DevModeGate.TAPS_TO_UNLOCK, result.taps)
        assertEquals(Feedback.AlreadyUnlocked, result.feedback)
    }
}
