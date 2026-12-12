package io.github.deskezz_exe.videostudio.install

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.os.Build

/** Whether the device can run the video tools. Sizes are in bytes. */
data class DeviceCheck(
    val arm64: Boolean,
    val memory: Long,
    val freeSpace: Long,
    val requiredSpace: Long,
) {
    val enoughMemory get() = memory >= REQUIRED_MEMORY
    val enoughSpace get() = freeSpace >= requiredSpace
    val passed get() = arm64 && enoughMemory && enoughSpace

    companion object {
        private const val GIGABYTE = 1_000_000_000L

        /** The kernel keeps a part for itself, so devices sold with 4 GB report about 3.6 GB. */
        const val REQUIRED_MEMORY = 34 * GIGABYTE / 10

        /** The archive, the unpacked system and room for the first videos. */
        const val REQUIRED_SPACE = 6 * GIGABYTE

        @SuppressLint("UsableSpace") // Nothing is allocated; the user only learns whether there is room.
        fun of(context: Context, alreadyDownloaded: Long): DeviceCheck {
            val memory = ActivityManager.MemoryInfo().also {
                context.getSystemService(ActivityManager::class.java).getMemoryInfo(it)
            }
            return DeviceCheck(
                arm64 = "arm64-v8a" in Build.SUPPORTED_64_BIT_ABIS,
                memory = memory.totalMem,
                freeSpace = context.filesDir.usableSpace,
                requiredSpace = REQUIRED_SPACE - alreadyDownloaded,
            )
        }
    }
}
