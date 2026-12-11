package io.github.deskezz_exe.videostudio.update

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class GitHubRelease(
    @SerialName("tag_name") val tagName: String,
    val body: String? = null,
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubAsset> = emptyList(),
)

@Serializable
data class GitHubAsset(
    val name: String,
    @SerialName("browser_download_url") val downloadUrl: String,
    val size: Long = 0,
)

/** A newer release that can be downloaded: the APK and the file with its SHA-256 checksum. */
data class AvailableUpdate(
    val version: AppVersion,
    val notes: String,
    val apk: GitHubAsset,
    val checksum: GitHubAsset,
    val pageUrl: String,
)

object GitHubReleases {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<GitHubRelease> = json.decodeFromString(text)

    /**
     * Picks the newest release that is newer than [current] and has an APK with a checksum next to it.
     * A pre-release build is offered pre-releases too; a stable build only ever sees stable releases.
     */
    fun selectUpdate(releases: List<GitHubRelease>, current: AppVersion): AvailableUpdate? =
        releases.asSequence()
            .filterNot { it.draft }
            .mapNotNull { release -> AppVersion.parse(release.tagName)?.let { release to it } }
            .filter { (release, version) ->
                current.isPreRelease || (!release.prerelease && !version.isPreRelease)
            }
            .filter { (_, version) -> version > current }
            .mapNotNull { (release, version) -> release.toUpdate(version) }
            .maxByOrNull { it.version }

    private fun GitHubRelease.toUpdate(version: AppVersion): AvailableUpdate? {
        val apk = assets.firstOrNull { it.name.endsWith(".apk") } ?: return null
        val checksum = assets.firstOrNull { it.name == "${apk.name}.sha256" } ?: return null
        return AvailableUpdate(
            version = version,
            notes = formatNotes(body.orEmpty()),
            apk = apk,
            checksum = checksum,
            pageUrl = htmlUrl,
        )
    }

    /**
     * Turns the Markdown of release notes into plain text for a dialog: headings lose their `#`,
     * list items get a bullet, wrapped list lines are joined and inline Markdown marks are dropped.
     */
    fun formatNotes(markdown: String): String {
        val lines = mutableListOf<String>()
        for (raw in markdown.replace("\r\n", "\n").lines()) {
            val line = raw.trimEnd()
            val trimmed = line.trimStart()
            when {
                trimmed.isEmpty() -> if (lines.lastOrNull()?.isNotEmpty() == true) lines += ""
                trimmed.startsWith("#") -> lines += trimmed.trimStart('#').trim()
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> lines += "• " + trimmed.drop(2).trim()
                line.startsWith(" ") && lines.lastOrNull()?.startsWith("• ") == true ->
                    lines[lines.lastIndex] = lines.last() + " " + trimmed
                else -> lines += trimmed
            }
        }
        return lines.joinToString("\n")
            .replace("**", "")
            .replace("`", "")
            .trim()
    }

    /** Reads the hash from a `sha256sum` line (`<hex>  <file name>`); null if it is not a SHA-256 hash. */
    fun parseChecksum(text: String): String? =
        text.trim().split(Regex("\\s+")).firstOrNull()
            ?.lowercase()
            ?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
}
