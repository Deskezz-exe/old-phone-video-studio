package io.github.deskezz_exe.videostudio.ui.devmode

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.deskezz_exe.videostudio.BuildConfig
import io.github.deskezz_exe.videostudio.linux.Diagnostics
import io.github.deskezz_exe.videostudio.linux.InstallProgress
import io.github.deskezz_exe.videostudio.linux.LinuxEnvironment
import io.github.deskezz_exe.videostudio.linux.LinuxPaths
import io.github.deskezz_exe.videostudio.linux.RootfsImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LinuxConsoleState(
    val installed: Boolean = false,
    val task: Task? = null,
    val progress: InstallProgress? = null,
    val log: List<String> = emptyList(),
) {
    enum class Task { Install, Remove, Diagnostics, Command }
}

/** Installs the Debian system and runs commands in it, one task at a time, for developer mode. */
class LinuxConsoleViewModel(application: Application) : AndroidViewModel(application) {
    private val paths = LinuxPaths.of(application)
    private val environment = LinuxEnvironment(paths)
    private val log = LogBuffer(MAX_LOG_LINES)
    private var job: Job? = null

    private val _state = MutableStateFlow(LinuxConsoleState(installed = environment.isInstalled))
    val state: StateFlow<LinuxConsoleState> = _state.asStateFlow()

    fun install() = start(LinuxConsoleState.Task.Install) {
        val image = RootfsImage.DebianSlim
        log.add("Installing ${image.name}")
        var lastShown = 0L
        environment.install(image) { progress ->
            // Thousands of updates arrive per second; the screen needs only a few.
            val now = System.nanoTime()
            if (now - lastShown > PROGRESS_INTERVAL_NS) {
                lastShown = now
                _state.update { it.copy(progress = progress) }
            }
        }
        log.add("Installed")
    }

    fun remove() = start(LinuxConsoleState.Task.Remove) {
        environment.remove()
        log.add("Removed")
    }

    fun diagnose() = start(LinuxConsoleState.Task.Diagnostics) {
        log.add("App ${BuildConfig.VERSION_NAME}")
        val works = Diagnostics(environment, paths, log::add).run()
        log.add(if (works) "RESULT: Debian works" else "RESULT: Debian does not work yet")
    }

    fun run(command: String) {
        if (command.isBlank()) return
        start(LinuxConsoleState.Task.Command) {
            log.add("# $command")
            val code = environment.run(command, onLine = log::add)
            if (code != 0) log.add("exit code $code")
        }
    }

    fun stop() {
        job?.cancel()
    }

    fun clearLog() {
        log.clear()
        showLog()
    }

    private fun start(task: LinuxConsoleState.Task, block: suspend () -> Unit) {
        if (_state.value.task != null) return
        _state.update { it.copy(task = task, progress = null) }
        job = viewModelScope.launch {
            // Programs can print faster than the screen can draw, so the log is shown in batches.
            val refresher = launch {
                while (true) {
                    showLog()
                    delay(LOG_INTERVAL_MS)
                }
            }
            try {
                block()
            } catch (e: CancellationException) {
                log.add("Stopped")
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "$task failed", e)
                log.add("$task failed: $e")
            } finally {
                refresher.cancel()
                _state.update {
                    it.copy(
                        installed = environment.isInstalled,
                        task = null,
                        progress = null,
                        log = log.snapshot(),
                    )
                }
            }
        }
    }

    private fun showLog() = _state.update { it.copy(log = log.snapshot()) }

    private companion object {
        const val TAG = "LinuxConsole"
        const val MAX_LOG_LINES = 2_000
        const val LOG_INTERVAL_MS = 150L
        const val PROGRESS_INTERVAL_NS = 100_000_000L
    }
}
