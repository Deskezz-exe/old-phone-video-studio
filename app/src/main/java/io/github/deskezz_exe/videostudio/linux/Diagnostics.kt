package io.github.deskezz_exe.videostudio.linux

import android.annotation.SuppressLint
import android.os.Build
import java.io.File
import java.io.IOException

/**
 * Checks step by step that Linux programs can run on this device and writes down everything needed to
 * find out why if they cannot. The output is for developers, so it is not translated.
 */
class Diagnostics(
    private val environment: LinuxEnvironment,
    private val paths: LinuxPaths,
    private val log: (String) -> Unit,
) {
    /** Returns true if a command inside Debian worked. */
    @SuppressLint("UsableSpace") // Only reported, nothing is allocated.
    suspend fun run(): Boolean {
        log("== Device")
        log("${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        log("kernel ${System.getProperty("os.version")}, abi ${Build.SUPPORTED_ABIS.joinToString()}")
        log("free space ${paths.home.parentFile?.usableSpace?.div(MEGABYTE)} MB")
        log("native dir ${paths.nativeLibraryDir}")
        paths.nativeLibraryDir.listFiles().orEmpty().sortedBy(File::getName).forEach {
            log("  ${it.name} ${it.length()} bytes, executable=${it.canExecute()}")
        }

        log("== proot")
        val prootStarts = step { environment.runProot("--version", onLine = log) }
        if (!prootStarts) {
            logSystemMessages()
            return false
        }
        if (environment.installedVersion == null) {
            log("Debian is not installed, skipping the rest")
            return false
        }

        log("== Debian")
        if (!step { environment.run(SYSTEM_CHECK, onLine = log) }) {
            log("== Debian without seccomp acceleration")
            step { environment.run(SYSTEM_CHECK, mapOf("PROOT_NO_SECCOMP" to "1"), log) }
            log("== Debian, verbose")
            var lines = 0
            step {
                environment.run("true", mapOf("PROOT_VERBOSE" to "2")) { if (lines++ < MAX_VERBOSE_LINES) log(it) }
            }
            logSystemMessages()
            return false
        }

        log("== Files, processes and network")
        step { environment.run(FEATURE_CHECK, onLine = log) }
        return true
    }

    private suspend fun step(block: suspend () -> Int): Boolean {
        val started = System.nanoTime()
        val code = try {
            block()
        } catch (e: IOException) {
            log("could not start: ${e.message}")
            return false
        }
        log("exit code $code, ${(System.nanoTime() - started) / 1_000_000} ms")
        return code == 0
    }

    private suspend fun logSystemMessages() {
        log("== Recent messages of this app in the system log")
        step { environment.runOnHost("/system/bin/logcat", "-d", "-t", "80", onLine = log) }
    }

    private companion object {
        const val MEGABYTE = 1024 * 1024
        const val MAX_VERBOSE_LINES = 150

        const val SYSTEM_CHECK = "head -n 2 /etc/os-release && uname -srm && id && echo bash \$BASH_VERSION"

        val FEATURE_CHECK = """
            check() { if eval "${'$'}2" >/tmp/check.log 2>&1; then echo "ok    ${'$'}1"; else echo "FAIL  ${'$'}1: ${'$'}(tail -n 1 /tmp/check.log)"; fi; }
            rm -rf /tmp/check && mkdir -p /tmp/check && cd /tmp/check || exit 1
            check "write and read" 'echo hi > a && grep -q hi a'
            check "symbolic link" 'ln -s a s && grep -q hi s'
            check "hard link" 'ln a h && grep -q hi h'
            check "rename over" 'echo new > b && mv b a && grep -q new a'
            check "chmod and run" 'printf "#!/bin/sh\necho run\n" > r && chmod +x r && ./r | grep -q run'
            check "pipes and perl" 'perl -e "print 6*7" | grep -q 42'
            check "shared memory dir" 'echo x > /dev/shm/check-shm && rm /dev/shm/check-shm'
            check "read /proc/self" 'grep -q Name /proc/self/status'
            check "read /proc/stat" 'head -n 1 /proc/stat'
            check "name resolution" 'getent ahostsv4 deb.debian.org'
            check "apt download" 'timeout 90 apt-get update'
            cd / && rm -rf /tmp/check /tmp/check.log
            time (for i in ${'$'}(seq 100); do /bin/true; done)
        """.trimIndent()
    }
}
