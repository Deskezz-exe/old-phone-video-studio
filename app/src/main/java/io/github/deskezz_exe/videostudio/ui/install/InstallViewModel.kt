package io.github.deskezz_exe.videostudio.ui.install

import android.Manifest
import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.deskezz_exe.videostudio.StudioApplication
import io.github.deskezz_exe.videostudio.install.DeviceCheck
import io.github.deskezz_exe.videostudio.install.InstallService
import io.github.deskezz_exe.videostudio.install.InstallState
import io.github.deskezz_exe.videostudio.ui.navigation.Route
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class InstallUiState(
    val install: InstallState,
    val device: DeviceCheck,
    val downloadSize: Long,
    val notificationsAllowed: Boolean = true,
    val backgroundAllowed: Boolean = true,
)

class InstallViewModel(application: Application) : AndroidViewModel(application) {
    private val installer = (application as StudioApplication).installer

    /** Where the app opens: past the introduction if it was seen, past the installation if it is complete. */
    val startRoute: Route = when (val state = installer.state.value) {
        InstallState.Installed -> Route.Chat
        is InstallState.Idle -> if (state.downloaded > 0) Route.Install else Route.Onboarding
        // The installation went on while the screen was gone.
        else -> Route.Install
    }

    private val surroundings = MutableStateFlow(readSurroundings())

    val state: StateFlow<InstallUiState> =
        combine(installer.state, surroundings) { install, around -> around.copy(install = install) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), surroundings.value)

    init {
        viewModelScope.launch {
            installer.discardUnfinishedUnpacking()
            refresh()
        }
    }

    /** Space and permissions change outside the app, so the screen asks again each time it is shown. */
    fun refresh() {
        surroundings.value = readSurroundings()
    }

    fun start() = InstallService.start(getApplication())

    fun stop() = InstallService.stop(getApplication())

    @SuppressLint("BatteryLife") // Long installs and renders with the screen off are what the app is for.
    fun backgroundPermissionIntent() = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        "package:${getApplication<Application>().packageName}".toUri(),
    )

    private fun readSurroundings(): InstallUiState {
        val context = getApplication<Application>()
        return InstallUiState(
            install = installer.state.value,
            device = DeviceCheck.of(context, installer.spaceAlreadyTaken),
            downloadSize = installer.image.size,
            notificationsAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
            backgroundAllowed = context.getSystemService(PowerManager::class.java)
                .isIgnoringBatteryOptimizations(context.packageName),
        )
    }
}
