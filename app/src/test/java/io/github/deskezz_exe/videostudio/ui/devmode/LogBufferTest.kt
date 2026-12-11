package io.github.deskezz_exe.videostudio.ui.devmode

import org.junit.Assert.assertEquals
import org.junit.Test

class LogBufferTest {
    @Test
    fun `keeps only the last lines`() {
        val log = LogBuffer(capacity = 2)
        listOf("a", "b", "c").forEach(log::add)
        assertEquals(listOf("b", "c"), log.snapshot())
    }

    @Test
    fun `drops colour codes`() {
        val log = LogBuffer(capacity = 2)
        log.add("\u001B[1;32mok\u001B[0m done")
        assertEquals(listOf("ok done"), log.snapshot())
    }
}
