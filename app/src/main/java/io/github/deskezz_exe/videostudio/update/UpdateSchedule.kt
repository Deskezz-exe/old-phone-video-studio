package io.github.deskezz_exe.videostudio.update

/** How often the app looks for a new version on its own. */
object UpdateSchedule {
    const val INTERVAL_MS: Long = 24L * 60 * 60 * 1000

    /** True if the last successful check is a day old, missing, or in the future (the clock was changed). */
    fun isCheckDue(lastCheckedAt: Long?, now: Long): Boolean =
        lastCheckedAt == null || now < lastCheckedAt || now - lastCheckedAt >= INTERVAL_MS
}
