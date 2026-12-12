package io.github.deskezz_exe.videostudio.install

import android.annotation.SuppressLint
import android.os.SystemClock
import android.util.Log
import io.github.deskezz_exe.videostudio.linux.EnvironmentImage
import io.github.deskezz_exe.videostudio.linux.LinuxEnvironment
import io.github.deskezz_exe.videostudio.linux.LinuxPaths
import io.github.deskezz_exe.videostudio.linux.RootfsExtractor
import io.github.deskezz_exe.videostudio.net.Http
import io.github.deskezz_exe.videostudio.net.HttpStatusException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/**
 * Downloads, verifies, unpacks and checks the Linux environment.
 *
 * Everything already done is kept on disk, so after a lost connection or a killed app [install] goes on
 * from there: the download continues at the same byte, and unpacking starts over without downloading.
 */
class EnvironmentInstaller(
    private val paths: LinuxPaths,
    private val environment: LinuxEnvironment,
    val image: EnvironmentImage,
) {
    private val archive = File(paths.downloads, "environment-${image.version}.tar.gz")
    private val running = Mutex()

    private val _state = MutableStateFlow(stateOnDisk())
    val state: StateFlow<InstallState> = _state.asStateFlow()

    val downloaded: Long get() = maxOf(archive.length(), Http.partialOf(archive).length())

    /** How much of the space that a new installation needs is already in use by this one. */
    val spaceAlreadyTaken: Long
        get() = downloaded + if (environment.installedVersion == image.version) image.unpackedSize else 0

    /** Frees the space of an unpacking that was cut short; it starts over anyway. */
    suspend fun discardUnfinishedUnpacking() {
        if (!running.tryLock()) return
        try {
            withContext(Dispatchers.IO) { RootfsExtractor.delete(paths.rootfsPartial) }
        } catch (e: IOException) {
            Log.w(TAG, "Could not delete unfinished files", e)
        } finally {
            running.unlock()
        }
    }

    /** Re-reads what is on disk, for example after the environment was removed. */
    fun refresh() {
        if (!running.isLocked) _state.value = stateOnDisk()
    }

    suspend fun install() {
        running.lock()
        var step = InstallStep.Download
        try {
            withContext(Dispatchers.IO) {
                if (environment.installedVersion != image.version) {
                    prepareDownloads()
                    if (archive.length() != image.size) download()
                    step = InstallStep.Verify
                    verify()
                    step = InstallStep.Unpack
                    unpack()
                }
                step = InstallStep.Check
                check()
                archive.delete()
            }
            _state.value = InstallState.Installed
        } catch (e: CancellationException) {
            _state.value = stateOnDisk()
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "$step failed", e)
            _state.value = InstallState.Failed(step, reasonOf(e), e.message ?: e.toString())
        } finally {
            running.unlock()
        }
    }

    private fun stateOnDisk(): InstallState =
        // The archive is deleted only after the final check, so its presence means unfinished work.
        if (environment.installedVersion == image.version && !archive.exists()) {
            InstallState.Installed
        } else {
            InstallState.Idle(downloaded)
        }

    /** Leaves only files of this version. */
    private fun prepareDownloads() {
        paths.downloads.mkdirs()
        val wanted = setOf(archive, Http.partialOf(archive))
        paths.downloads.listFiles().orEmpty().filterNot { it in wanted }.forEach { it.delete() }
    }

    private suspend fun download() {
        val speed = SpeedMeter()
        var failuresInARow = 0
        while (true) {
            val before = downloaded
            show(InstallState.Running(InstallStep.Download, before, image.size), force = true)
            try {
                Http.downloadResumable(image.url, archive, image.size) { received ->
                    val rate = speed.add(SystemClock.elapsedRealtime(), received)
                    show(InstallState.Running(InstallStep.Download, received, image.size, rate))
                }
                return
            } catch (e: IOException) {
                if (e is HttpStatusException && e.code in 400..499 && e.code !in RETRIED_CODES) throw e
                if (isDiskFull()) throw e
                Log.i(TAG, "Download interrupted at $downloaded: $e")
                failuresInARow = if (downloaded > before) 0 else failuresInARow + 1
                // Waits for the connection as long as it takes; the user can stop the installation.
                show(
                    InstallState.Running(
                        InstallStep.Download, downloaded, image.size, waitingForNetwork = true,
                    ),
                    force = true,
                )
                speed.reset()
                delay(RETRY_DELAYS_MS[failuresInARow.coerceAtMost(RETRY_DELAYS_MS.lastIndex)])
            }
        }
    }

    private suspend fun verify() = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(256 * 1024)
        var done = 0L
        archive.inputStream().use { input ->
            while (true) {
                ensureActive()
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
                done += read
                show(InstallState.Running(InstallStep.Verify, done, image.size))
            }
        }
        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }
        if (sha256 != image.sha256) {
            archive.delete()
            throw CorruptArchiveException("SHA-256 is $sha256, expected ${image.sha256}")
        }
    }

    private suspend fun unpack() {
        show(InstallState.Running(InstallStep.Unpack, 0, image.entries.toLong()), force = true)
        environment.unpack(archive, image.version) { done ->
            show(InstallState.Running(InstallStep.Unpack, done.toLong(), image.entries.toLong()))
        }
    }

    /** Starts every tool once: a program that does not start here would fail in the middle of a video. */
    private suspend fun check() {
        val output = mutableListOf<String>()
        TOOL_CHECKS.forEachIndexed { index, script ->
            show(
                InstallState.Running(InstallStep.Check, index.toLong(), TOOL_CHECKS.size.toLong()),
                force = true,
            )
            output.clear()
            val code = environment.run(script) { if (output.size < MAX_OUTPUT_LINES) output += it }
            if (code != 0) {
                throw ToolCheckException("$script: exit code $code\n${output.joinToString("\n")}")
            }
        }
    }

    private var lastShown = 0L

    /** Progress changes thousands of times per second; the screen and the notification need only a few. */
    private fun show(state: InstallState.Running, force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastShown < SHOW_INTERVAL_MS) return
        lastShown = now
        _state.value = state
    }

    private fun reasonOf(e: Exception) = when {
        e is CorruptArchiveException -> InstallFailure.Corrupt
        e is ToolCheckException -> InstallFailure.ToolsDoNotStart
        e is HttpStatusException -> InstallFailure.Unavailable
        e is IOException && isDiskFull() -> InstallFailure.NoSpace
        else -> InstallFailure.Unknown
    }

    @SuppressLint("UsableSpace") // The question is whether the last write could have run out of space.
    private fun isDiskFull() = paths.home.usableSpace < DISK_FULL_BYTES

    private class CorruptArchiveException(message: String) : IOException(message)
    private class ToolCheckException(message: String) : IOException(message)

    private companion object {
        const val TAG = "EnvironmentInstaller"
        const val SHOW_INTERVAL_MS = 250L
        const val DISK_FULL_BYTES = 64L * 1024 * 1024
        const val MAX_OUTPUT_LINES = 40
        val RETRY_DELAYS_MS = longArrayOf(2_000, 5_000, 10_000, 15_000)

        /** Request timeout and too many requests are worth another try, unlike other client errors. */
        val RETRIED_CODES = setOf(408, 429)

        val TOOL_CHECKS = listOf(
            "node --version",
            "ffmpeg -hide_banner -version",
            "\"\$HYPERFRAMES_BROWSER_PATH\" --version",
            "hyperframes --version",
            "opencode --version",
        )
    }
}
