package io.github.deskezz_exe.videostudio.linux

import io.github.deskezz_exe.videostudio.net.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.zip.GZIPInputStream

/** A downloadable root file system (tar.gz) with a pinned checksum. */
data class RootfsImage(val name: String, val url: String, val sha256: String, val entries: Int) {
    companion object {
        /** Official minimal Debian 13 (trixie) image for arm64, dated 2026-11-23. */
        val DebianSlim = RootfsImage(
            name = "debian-13-slim-arm64",
            url = "https://raw.githubusercontent.com/debuerreotype/docker-debian-artifacts/" +
                "657d5664bd8e7d6833fa48225b8110774cc17666/trixie/slim/oci/blobs/rootfs.tar.gz",
            sha256 = "48fb00926fe468d83ca04ee6775f36350d17e0f328dfcb03aadb5de0c52ae3f6",
            entries = 3264,
        )
    }
}

sealed interface InstallProgress {
    data class Downloading(val received: Long, val total: Long) : InstallProgress
    data class Unpacking(val done: Int, val total: Int) : InstallProgress
}

/** The Debian system inside app storage: installs it, removes it and runs commands in it. */
class LinuxEnvironment(private val paths: LinuxPaths) {
    private val runner = ProcessRunner(paths.home)
    private val command = ProotCommand(paths)
    private val changes = Mutex()

    val isInstalled: Boolean get() = paths.rootfs.isDirectory

    /** Downloads, verifies and unpacks [image]. An interrupted install leaves nothing usable behind. */
    suspend fun install(image: RootfsImage, onProgress: (InstallProgress) -> Unit) = changes.withLock {
        withContext(Dispatchers.IO) {
            val archive = File(paths.downloads, "${image.name}.tar.gz")
            paths.downloads.mkdirs()
            try {
                val sha256 = Http.download(image.url, archive) { received, total ->
                    onProgress(InstallProgress.Downloading(received, total))
                }
                if (sha256 != image.sha256) {
                    throw IOException("Wrong SHA-256 of ${image.name}: $sha256")
                }
                RootfsExtractor.delete(paths.rootfsPartial)
                archive.inputStream().use { file ->
                    GZIPInputStream(file, 64 * 1024).use { tar ->
                        RootfsExtractor.extract(tar, paths.rootfsPartial) { done ->
                            ensureActive()
                            onProgress(InstallProgress.Unpacking(done, image.entries))
                        }
                    }
                }
                configure(paths.rootfsPartial)
                RootfsExtractor.delete(paths.rootfs)
                if (!paths.rootfsPartial.renameTo(paths.rootfs)) {
                    throw IOException("Could not move the unpacked system into place")
                }
            } finally {
                archive.delete()
            }
        }
    }

    suspend fun remove() = changes.withLock {
        withContext(Dispatchers.IO) {
            RootfsExtractor.delete(paths.rootfsPartial)
            RootfsExtractor.delete(paths.rootfs)
        }
    }

    /** Runs [script] with bash inside Debian and returns its exit code. */
    suspend fun run(
        script: String,
        extraEnvironment: Map<String, String> = emptyMap(),
        onLine: (String) -> Unit,
    ): Int = start(command.shell(script, extraEnvironment), onLine)

    /** Runs proot itself, to check that Android lets the app start it. */
    suspend fun runProot(vararg options: String, onLine: (String) -> Unit): Int =
        start(command.proot(*options), onLine)

    /** Runs an Android program, for diagnostics. */
    suspend fun runOnHost(vararg args: String, onLine: (String) -> Unit): Int =
        start(CommandSpec(args.toList(), emptyMap()), onLine)

    private suspend fun start(spec: CommandSpec, onLine: (String) -> Unit): Int {
        withContext(Dispatchers.IO) { paths.prootTmp.mkdirs() }
        return runner.run(spec, onLine)
    }

    /** Android has no /etc/resolv.conf to share, so the guest gets its own network settings. */
    private fun configure(rootfs: File) {
        File(rootfs, "etc/resolv.conf").writeText("nameserver 1.1.1.1\nnameserver 8.8.8.8\n")
        File(rootfs, "etc/hosts").writeText("127.0.0.1 localhost\n::1 localhost ip6-localhost ip6-loopback\n")
        File(rootfs, "etc/hostname").writeText("localhost\n")
    }
}
