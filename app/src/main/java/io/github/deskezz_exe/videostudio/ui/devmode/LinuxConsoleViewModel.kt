package io.github.deskezz_exe.videostudio.ui.devmode

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.deskezz_exe.videostudio.BuildConfig
import io.github.deskezz_exe.videostudio.StudioApplication
import io.github.deskezz_exe.videostudio.linux.Diagnostics
import io.github.deskezz_exe.videostudio.linux.RenderTest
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
    val log: List<String> = emptyList(),
) {
    enum class Task { Remove, Diagnostics, RenderTest, Command }
}

/** Runs commands in the Debian system, one task at a time, for developer mode. */
class LinuxConsoleViewModel(application: Application) : AndroidViewModel(application) {
    private val studio = application as StudioApplication
    private val paths = studio.linuxPaths
    private val environment = studio.linux
    private val log = LogBuffer(MAX_LOG_LINES)
    private var job: Job? = null

    private val _state = MutableStateFlow(LinuxConsoleState(installed = environment.installedVersion != null))
    val state: StateFlow<LinuxConsoleState> = _state.asStateFlow()

    fun remove() = start(LinuxConsoleState.Task.Remove) {
        environment.remove()
        studio.installer.refresh()
        log.add("Removed")
    }

    fun diagnose() = start(LinuxConsoleState.Task.Diagnostics) {
        log.add("App ${BuildConfig.VERSION_NAME}")
        val works = Diagnostics(environment, paths, log::add).run()
        log.add(if (works) "RESULT: Debian works" else "RESULT: Debian does not work yet")
    }

    fun renderTest() = start(LinuxConsoleState.Task.RenderTest) {
        val works = RenderTest(environment, log::add).run()
        log.add(if (works) "RESULT: rendering works" else "RESULT: rendering does not work yet")
    }

    /** The environment may have been installed on another screen meanwhile. */
    fun refresh() = _state.update { it.copy(installed = environment.installedVersion != null) }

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
        _state.update { it.copy(task = task) }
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
                        installed = environment.installedVersion != null,
                        task = null,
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
    }
}
