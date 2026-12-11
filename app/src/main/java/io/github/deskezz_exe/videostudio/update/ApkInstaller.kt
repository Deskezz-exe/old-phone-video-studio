package io.github.deskezz_exe.videostudio.update

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.net.toUri
import java.io.File

/** Hands a downloaded APK to the system package installer. */
object ApkInstaller {
    private const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    /** Whether the user has allowed this app to install other apps (required since Android 8). */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Opens the system screen where the user allows this app to install apps. */
    fun permissionSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())

    fun installIntent(context: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, APK_MIME_TYPE)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Reads the package name and version code from an APK file, or null if it is not a readable APK. */
    fun readPackage(context: Context, apk: File): Pair<String, Long>? {
        @Suppress("DEPRECATION")
        val info = context.packageManager.getPackageArchiveInfo(apk.path, 0) ?: return null
        return info.packageName to PackageInfoCompat.getLongVersionCode(info)
    }
}
