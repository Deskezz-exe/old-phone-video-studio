package io.github.deskezz_exe.videostudio

import android.app.Application
import io.github.deskezz_exe.videostudio.install.EnvironmentInstaller
import io.github.deskezz_exe.videostudio.linux.CurrentEnvironment
import io.github.deskezz_exe.videostudio.linux.LinuxEnvironment
import io.github.deskezz_exe.videostudio.linux.LinuxPaths

/** Holds what screens and services share for the life of the process. */
class StudioApplication : Application() {
    val linuxPaths by lazy { LinuxPaths.of(this) }
    val linux by lazy { LinuxEnvironment(linuxPaths) }
    val installer by lazy { EnvironmentInstaller(linuxPaths, linux, CurrentEnvironment) }
}
