package io.github.deskezz_exe.videostudio.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleasesTest {

    private fun release(tag: String, prerelease: Boolean = tag.contains('-'), draft: Boolean = false, withChecksum: Boolean = true): String {
        val apk = "old-phone-video-studio-${tag.removePrefix("v")}.apk"
        val checksum = if (withChecksum) {
            """, {"name": "$apk.sha256", "browser_download_url": "https://example.org/$apk.sha256", "size": 100}"""
        } else {
            ""
        }
        return """
            {
              "tag_name": "$tag", "name": "$tag", "draft": $draft, "prerelease": $prerelease,
              "html_url": "https://example.org/releases/$tag", "body": "### Added\n\n- Thing in $tag",
              "author": {"login": "someone"}, "created_at": "2026-12-11T00:00:00Z",
              "assets": [{"name": "$apk", "browser_download_url": "https://example.org/$apk", "size": 15000000}$checksum]
            }
        """.trimIndent()
    }

    private fun releases(vararg items: String) = GitHubReleases.parse("[" + items.joinToString(",") + "]")

    private fun select(current: String, vararg items: String) =
        GitHubReleases.selectUpdate(releases(*items), AppVersion.parse(current)!!)?.version?.toString()

    @Test
    fun preReleaseBuildSeesNewestRelease() {
        assertEquals(
            "0.1.0-alpha.3",
            select("0.1.0-alpha.1", release("v0.1.0-alpha.2"), release("v0.1.0-alpha.3"), release("v0.1.0-alpha.1")),
        )
    }

    @Test
    fun preReleaseBuildMovesToStable() {
        assertEquals("0.1.0", select("0.1.0-alpha.5", release("v0.1.0"), release("v0.1.0-alpha.4")))
    }

    @Test
    fun stableBuildIgnoresPreReleases() {
        assertNull(select("0.1.0", release("v0.2.0-alpha.1")))
        assertEquals("0.1.1", select("0.1.0", release("v0.2.0-alpha.1"), release("v0.1.1")))
    }

    @Test
    fun stableBuildIgnoresStableTagsMarkedAsPreRelease() {
        assertNull(select("0.1.0", release("v0.1.1", prerelease = true)))
    }

    @Test
    fun skipsDraftsOlderVersionsAndReleasesWithoutChecksum() {
        assertNull(select("0.1.0-alpha.2", release("v0.1.0-alpha.3", draft = true)))
        assertNull(select("0.1.0-alpha.2", release("v0.1.0-alpha.2"), release("v0.1.0-alpha.1")))
        assertNull(select("0.1.0-alpha.2", release("v0.1.0-alpha.3", withChecksum = false)))
        assertNull(select("0.1.0-alpha.2", release("env-2026.12.11")))
    }

    @Test
    fun exposesAssetsAndNotes() {
        val update = GitHubReleases.selectUpdate(releases(release("v0.1.0-alpha.2")), AppVersion.parse("0.1.0-alpha.1")!!)!!
        assertEquals("https://example.org/old-phone-video-studio-0.1.0-alpha.2.apk", update.apk.downloadUrl)
        assertEquals(15_000_000L, update.apk.size)
        assertEquals("old-phone-video-studio-0.1.0-alpha.2.apk.sha256", update.checksum.name)
        assertEquals("Added\n\n• Thing in v0.1.0-alpha.2", update.notes)
    }

    @Test
    fun formatsChangelogMarkdown() {
        val markdown = """
            ### Added

            - Placeholder screens: onboarding and a hidden **developer mode**
              (tap the version in settings seven times).
            - `release.yml` workflow.

            ### Fixed

            * Crash on start.
        """.trimIndent()
        assertEquals(
            "Added\n\n" +
                "• Placeholder screens: onboarding and a hidden developer mode (tap the version in settings seven times).\n" +
                "• release.yml workflow.\n\n" +
                "Fixed\n\n" +
                "• Crash on start.",
            GitHubReleases.formatNotes(markdown),
        )
    }

    @Test
    fun parsesSha256SumOutput() {
        val hash = "a".repeat(32) + "0123456789ABCDEF".repeat(2)
        assertEquals(hash.lowercase(), GitHubReleases.parseChecksum("$hash  old-phone-video-studio-0.1.0.apk\n"))
        assertNull(GitHubReleases.parseChecksum("not a hash"))
        assertNull(GitHubReleases.parseChecksum(""))
    }
}
