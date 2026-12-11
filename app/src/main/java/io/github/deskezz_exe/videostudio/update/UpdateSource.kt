package io.github.deskezz_exe.videostudio.update

import io.github.deskezz_exe.videostudio.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Talks to GitHub: lists releases of the app repository and downloads release assets. */
class UpdateSource(private val repository: String = REPOSITORY) {

    suspend fun fetchReleases(): List<GitHubRelease> = withContext(Dispatchers.IO) {
        val text = open("https://api.github.com/repos/$repository/releases?per_page=30").use { connection ->
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.requireOk()
            connection.inputStream.bufferedReader().use { it.readText() }
        }
        GitHubReleases.parse(text)
    }

    suspend fun fetchText(url: String): String = withContext(Dispatchers.IO) {
        open(url).use { connection ->
            connection.requireOk()
            connection.inputStream.bufferedReader().use { it.readText() }
        }
    }

    /**
     * Downloads [url] into [target] and returns the SHA-256 of what was written, as lowercase hex.
     * [onProgress] gets the bytes received so far and the expected total (or -1 if unknown).
     */
    suspend fun download(url: String, target: File, onProgress: (Long, Long) -> Unit): String =
        withContext(Dispatchers.IO) {
            val digest = MessageDigest.getInstance("SHA-256")
            val partial = File(target.parentFile, target.name + ".part")
            open(url).use { connection ->
                connection.readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                connection.requireOk()
                val total = connection.contentLengthLong
                var received = 0L
                connection.inputStream.use { input ->
                    partial.outputStream().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            received += read
                            onProgress(received, total)
                        }
                    }
                }
                if (total >= 0 && received != total) throw IOException("Incomplete download: $received of $total")
            }
            if (!partial.renameTo(target)) throw IOException("Could not move the download into place")
            digest.digest().joinToString("") { "%02x".format(it) }
        }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "OldPhoneVideoStudio/${BuildConfig.APP_VERSION}")
        }

    private fun HttpURLConnection.requireOk() {
        val code = responseCode
        if (code !in 200..299) throw IOException("HTTP $code for $url")
    }

    private inline fun <T> HttpURLConnection.use(block: (HttpURLConnection) -> T): T =
        try {
            block(this)
        } finally {
            disconnect()
        }

    companion object {
        const val REPOSITORY = "Deskezz-exe/old-phone-video-studio"
        private const val CONNECT_TIMEOUT_MS = 15_000
        private const val READ_TIMEOUT_MS = 20_000
        private const val DOWNLOAD_READ_TIMEOUT_MS = 60_000
    }
}
