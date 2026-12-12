package io.github.deskezz_exe.videostudio.install

import androidx.annotation.StringRes
import io.github.deskezz_exe.videostudio.R

/** [weight] is the share of the whole installation, in percent. */
enum class InstallStep(internal val weight: Int, @StringRes val title: Int) {
    Download(70, R.string.install_step_download),
    Verify(3, R.string.install_step_verify),
    Unpack(24, R.string.install_step_unpack),
    Check(3, R.string.install_step_check),
}

enum class InstallFailure { NoSpace, Corrupt, Unavailable, ToolsDoNotStart, Unknown }

sealed interface InstallState {
    /** Nothing is running. [downloaded] is above zero if an earlier attempt was interrupted. */
    data class Idle(val downloaded: Long = 0) : InstallState

    /** [done] and [total] count bytes in all steps but [InstallStep.Unpack], which counts files. */
    data class Running(
        val step: InstallStep,
        val done: Long = 0,
        val total: Long = 0,
        val bytesPerSecond: Long? = null,
        val waitingForNetwork: Boolean = false,
    ) : InstallState {
        val stepFraction: Float get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f

        /** Progress of the whole installation; downloading takes most of the time. */
        val fraction: Float
            get() {
                val before = InstallStep.entries.filter { it < step }.sumOf { it.weight }
                return (before + step.weight * stepFraction) / InstallStep.entries.sumOf { it.weight }
            }

        val secondsLeft: Long? get() = bytesPerSecond?.takeIf { it > 0 }?.let { (total - done) / it }
    }

    data class Failed(val step: InstallStep, val reason: InstallFailure, val details: String) : InstallState

    data object Installed : InstallState
}
