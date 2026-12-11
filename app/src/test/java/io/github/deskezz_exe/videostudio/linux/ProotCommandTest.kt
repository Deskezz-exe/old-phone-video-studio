package io.github.deskezz_exe.videostudio.linux

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ProotCommandTest {
    private val paths = LinuxPaths(File("/app/lib"), File("/data/linux"), File("/cache/linux"))

    @Test
    fun `runs the script with bash in a clean environment`() {
        val spec = ProotCommand(paths).shell("echo 'a b' | cat", mapOf("PROOT_NO_SECCOMP" to "1"))

        assertEquals(paths.proot.path, spec.args.first())
        assertTrue("--rootfs=${paths.rootfs.path}" in spec.args)
        val guest = spec.args.drop(spec.args.indexOf("/usr/bin/env"))
        assertEquals("-i", guest[1])
        assertEquals(listOf("/bin/bash", "-c", "echo 'a b' | cat"), guest.takeLast(3))
        // Variables of proot stay on the host side.
        assertTrue(guest.none { it.startsWith("PROOT_") || it.startsWith("LD_LIBRARY_PATH") })
        assertEquals(paths.loader.path, spec.environment["PROOT_LOADER"])
        assertEquals("1", spec.environment["PROOT_NO_SECCOMP"])
    }
}
