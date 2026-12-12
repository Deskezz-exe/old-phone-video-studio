package io.github.deskezz_exe.videostudio.linux

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

/** The Debian system inside app storage: unpacks it, removes it and runs commands in it. */
class LinuxEnvironment(private val paths: LinuxPaths) {
    private val runner = ProcessRunner(paths.home)
    private val command = ProotCommand(paths)
    private val changes = Mutex()

    /** Version of the installed environment; null if there is none. */
    val installedVersion: Int?
        get() = File(paths.rootfs, VERSION_FILE).takeIf(File::isFile)?.readText()?.trim()?.toIntOrNull()

    /** Replaces the system with the one from [archive] (tar.gz). If interrupted, the old one stays. */
    suspend fun unpack(archive: File, version: Int, onEntry: (Int) -> Unit) = changes.withLock {
        withContext(Dispatchers.IO) {
            RootfsExtractor.delete(paths.rootfsPartial)
            archive.inputStream().use { file ->
                GZIPInputStream(file, 64 * 1024).use { tar ->
                    RootfsExtractor.extract(tar, paths.rootfsPartial) { done ->
                        ensureActive()
                        onEntry(done)
                    }
                }
            }
            configure(paths.rootfsPartial, version)
            RootfsExtractor.delete(paths.rootfs)
            if (!paths.rootfsPartial.renameTo(paths.rootfs)) {
                throw IOException("Could not move the unpacked system into place")
            }
        }
    }

    suspend fun remove() = changes.withLock {
        withContext(Dispatchers.IO) {
            RootfsExtractor.delete(paths.rootfsPartial)
            RootfsExtractor.delete(paths.rootfs)
        }
    }

    /** Runs [script] with bash inside Debian and returns its exit code. */
    suspend fun run(
        script: String,
        extraEnvironment: Map<String, String> = emptyMap(),
        onLine: (String) -> Unit,
    ): Int = start(command.shell(script, extraEnvironment), onLine)

    /** Runs proot itself, to check that Android lets the app start it. */
    suspend fun runProot(vararg options: String, onLine: (String) -> Unit): Int =
        start(command.proot(*options), onLine)

    /** Runs an Android program, for diagnostics. */
    suspend fun runOnHost(vararg args: String, onLine: (String) -> Unit): Int =
        start(CommandSpec(args.toList(), emptyMap()), onLine)

    private suspend fun start(spec: CommandSpec, onLine: (String) -> Unit): Int {
        withContext(Dispatchers.IO) { paths.prootTmp.mkdirs() }
        return runner.run(spec, onLine)
    }

    /** Android has no /etc/resolv.conf to share, so the guest gets its own network settings. */
    private fun configure(rootfs: File, version: Int) {
        File(rootfs, "etc/resolv.conf").writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        File(rootfs, "etc/hosts").writeText("127.0.0.1 localhost\n::1 localhost ip6-localhost ip6-loopback\n")
        File(rootfs, "etc/hostname").writeText("localhost\n")
        File(rootfs, VERSION_FILE).writeText("$version\n")
    }

    private companion object {
        const val VERSION_FILE = "etc/studio-environment"
    }
}
