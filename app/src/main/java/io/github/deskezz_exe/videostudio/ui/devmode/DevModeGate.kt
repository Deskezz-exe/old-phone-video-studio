package io.github.deskezz_exe.videostudio.ui.devmode

/**
 * Developer mode is hidden behind repeated taps on the version row, like in Android settings.
 * The first taps are silent; the last few show how many are left.
 */
object DevModeGate {
    const val TAPS_TO_UNLOCK = 7

    /** Start showing the countdown once this many taps or fewer remain. */
    const val COUNTDOWN_FROM = 4

    sealed interface Feedback {
        data object None : Feedback

        data class TapsLeft(val count: Int) : Feedback

        data object Unlocked : Feedback

        data object AlreadyUnlocked : Feedback
    }

    data class TapResult(val taps: Int, val unlocked: Boolean, val feedback: Feedback)

    fun onVersionTap(tapsSoFar: Int, unlocked: Boolean): TapResult {
        if (unlocked) {
            return TapResult(tapsSoFar, unlocked = true, feedback = Feedback.AlreadyUnlocked)
        }
        val taps = tapsSoFar + 1
        val left = TAPS_TO_UNLOCK - taps
        return when {
            left <= 0 -> TapResult(taps, unlocked = true, feedback = Feedback.Unlocked)
            left <= COUNTDOWN_FROM -> TapResult(taps, unlocked = false, feedback = Feedback.TapsLeft(left))
            else -> TapResult(taps, unlocked = false, feedback = Feedback.None)
        }
    }
}
