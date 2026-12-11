package io.github.deskezz_exe.videostudio.linux

import android.content.Context
import java.io.File

/** Where the Linux environment and the binaries that run it live. */
class LinuxPaths(val nativeLibraryDir: File, val home: File, val downloads: File) {
    val proot = File(nativeLibraryDir, "libproot.so")
    val loader = File(nativeLibraryDir, "libproot-loader.so")

    /** Root of the Debian file system. It exists only once unpacking has finished. */
    val rootfs = File(home, "rootfs")
    val rootfsPartial = File(home, "rootfs.part")

    /** Scratch space of proot itself, outside the guest. */
    val prootTmp = File(home, "tmp")

    companion object {
        fun of(context: Context) = LinuxPaths(
            nativeLibraryDir = File(context.applicationInfo.nativeLibraryDir),
            home = File(context.filesDir, "linux"),
            downloads = File(context.cacheDir, "linux"),
        )
    }
}
