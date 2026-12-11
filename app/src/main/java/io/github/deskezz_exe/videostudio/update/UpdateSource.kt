package io.github.deskezz_exe.videostudio.update

import io.github.deskezz_exe.videostudio.net.Http
import java.io.File

/** Talks to GitHub: lists releases of the app repository and downloads release assets. */
class UpdateSource(private val repository: String = REPOSITORY) {

    suspend fun fetchReleases(): List<GitHubRelease> =
        GitHubReleases.parse(
            Http.fetchText(
                url = "https://api.github.com/repos/$repository/releases?per_page=30",
                headers = mapOf(
                    "Accept" to "application/vnd.github+json",
                    "X-GitHub-Api-Version" to "2022-11-28",
                ),
            ),
        )

    suspend fun fetchText(url: String): String = Http.fetchText(url)

    /** See [Http.download]. */
    suspend fun download(url: String, target: File, onProgress: (Long, Long) -> Unit): String =
        Http.download(url, target, onProgress)

    companion object {
        const val REPOSITORY = "Deskezz-exe/old-phone-video-studio"
    }
}
