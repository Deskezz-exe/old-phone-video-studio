package io.github.deskezz_exe.videostudio.install

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InstallStateTest {

    @Test
    fun `overall progress never goes back from step to step`() {
        val fractions = InstallStep.entries.flatMap { step ->
            listOf(0L, 50L, 100L).map { InstallState.Running(step, it, 100).fraction }
        }

        assertEquals(0f, fractions.first(), 0.001f)
        assertEquals(1f, fractions.last(), 0.001f)
        assertTrue(fractions.zipWithNext().all { (before, after) -> after >= before - 0.0001f })
    }

    @Test
    fun `time left follows the speed`() {
        val state = InstallState.Running(InstallStep.Download, done = 400, total = 1_000)

        assertNull(state.secondsLeft)
        assertNull(state.copy(bytesPerSecond = 0).secondsLeft)
        assertEquals(6L, state.copy(bytesPerSecond = 100).secondsLeft)
    }

    @Test
    fun `speed is an average of the last seconds`() {
        val meter = SpeedMeter(windowMs = 4_000)

        assertNull(meter.add(0, 5_000))
        assertNull(meter.add(500, 5_500))
        assertEquals(1_000L, meter.add(2_000, 7_000))
        // The connection got ten times faster; old samples leave the window.
        (3..12).forEach { meter.add(it * 1_000L, 7_000L + (it - 2) * 10_000L) }
        assertEquals(10_000L, meter.add(13_000, 117_000))
    }

    @Test
    fun `device needs arm64, memory and space`() {
        val good = DeviceCheck(arm64 = true, memory = 3_600_000_000, freeSpace = 7, requiredSpace = 6)

        assertTrue(good.passed)
        assertTrue(!good.copy(arm64 = false).passed)
        assertTrue(!good.copy(memory = 2_900_000_000).passed)
        assertTrue(!good.copy(freeSpace = 5).passed)
    }
}
