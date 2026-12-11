package io.github.deskezz_exe.videostudio.update

/**
 * A version of the form `MAJOR.MINOR.PATCH[-(alpha|beta|rc).N]`, as used in release tags (with a leading `v`).
 *
 * Versions are ordered by [versionCode], which is also the Android versionCode of the build. The same
 * formula lives in the app's Gradle build script; the two must stay in sync.
 */
data class AppVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val stage: Stage = Stage.Stable,
    val preReleaseNumber: Int = 0,
) : Comparable<AppVersion> {

    enum class Stage(val label: String, val codeOffset: Int) {
        Alpha("alpha", 0),
        Beta("beta", 300),
        Rc("rc", 600),
        Stable("", 999),
    }

    val isPreRelease: Boolean get() = stage != Stage.Stable

    /** MAJOR * 10^7 + MINOR * 10^5 + PATCH * 10^3 + stage, where stage is N, 300 + N, 600 + N or 999. */
    val versionCode: Int
        get() {
            val stageCode = if (isPreRelease) stage.codeOffset + preReleaseNumber else stage.codeOffset
            return major * 10_000_000 + minor * 100_000 + patch * 1_000 + stageCode
        }

    override fun compareTo(other: AppVersion): Int = versionCode.compareTo(other.versionCode)

    override fun toString(): String =
        if (isPreRelease) "$major.$minor.$patch-${stage.label}.$preReleaseNumber" else "$major.$minor.$patch"

    companion object {
        private val pattern = Regex("""v?(\d{1,3})\.(\d{1,2})\.(\d{1,2})(?:-(alpha|beta|rc)\.(\d{1,3}))?""")

        /** Parses a version name or a release tag; returns null for anything outside the supported scheme. */
        fun parse(text: String): AppVersion? {
            val match = pattern.matchEntire(text.trim()) ?: return null
            val (major, minor, patch, stageLabel, number) = match.destructured
            if (major.toInt() > 200) return null
            if (stageLabel.isEmpty()) return AppVersion(major.toInt(), minor.toInt(), patch.toInt())
            val preReleaseNumber = number.toInt()
            if (preReleaseNumber !in 1..299) return null
            val stage = Stage.entries.first { it.label == stageLabel }
            return AppVersion(major.toInt(), minor.toInt(), patch.toInt(), stage, preReleaseNumber)
        }
    }
}
