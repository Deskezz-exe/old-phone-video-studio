package io.github.deskezz_exe.videostudio.ui

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.deskezz_exe.videostudio.ui.chat.ChatScreen
import io.github.deskezz_exe.videostudio.ui.devmode.DevModeScreen
import io.github.deskezz_exe.videostudio.ui.devmode.LinuxConsoleActions
import io.github.deskezz_exe.videostudio.ui.devmode.LinuxConsoleViewModel
import io.github.deskezz_exe.videostudio.ui.install.InstallActions
import io.github.deskezz_exe.videostudio.ui.install.InstallScreen
import io.github.deskezz_exe.videostudio.ui.install.InstallViewModel
import io.github.deskezz_exe.videostudio.ui.navigation.Route
import io.github.deskezz_exe.videostudio.ui.onboarding.OnboardingScreen
import io.github.deskezz_exe.videostudio.ui.settings.SettingsScreen
import io.github.deskezz_exe.videostudio.ui.update.UpdateDialog
import io.github.deskezz_exe.videostudio.update.UpdateViewModel

@Composable
fun VideoStudioApp(
    updates: UpdateViewModel = viewModel(),
    linuxConsole: LinuxConsoleViewModel = viewModel(),
    install: InstallViewModel = viewModel(),
) {
    val updateState by updates.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(install.startRoute)
    var devModeUnlocked by rememberSaveable { mutableStateOf(false) }
    val goBack: () -> Unit = { backStack.removeLastOrNull() }

    NavDisplay(
        backStack = backStack,
        onBack = goBack,
        entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
        entryProvider = entryProvider {
            entry<Route.Onboarding> {
                OnboardingScreen(onStart = { backStack.add(Route.Install) })
            }
            entry<Route.Install> {
                InstallRoute(
                    viewModel = install,
                    onBack = goBack.takeIf { backStack.size > 1 },
                    // Once the environment is ready there is nothing to go back to.
                    onReady = { backStack.replaceAllWith(Route.Chat) },
                )
            }
            entry<Route.Chat> {
                ChatScreen(onOpenSettings = { backStack.add(Route.Settings) })
            }
            entry<Route.Settings> {
                SettingsScreen(
                    updateState = updateState,
                    onUpdateClick = updates::onSettingsClick,
                    onAutoCheckChange = updates::setAutoCheck,
                    devModeUnlocked = devModeUnlocked,
                    onDevModeUnlocked = { devModeUnlocked = true },
                    onOpenDevMode = { backStack.add(Route.DevMode) },
                    onBack = goBack,
                )
            }
            entry<Route.DevMode> {
                val linux by linuxConsole.state.collectAsStateWithLifecycle()
                LaunchedEffect(linuxConsole) { linuxConsole.refresh() }
                DevModeScreen(
                    linux = linux,
                    linuxActions = remember(linuxConsole) {
                        LinuxConsoleActions(
                            install = { backStack.add(Route.Install) },
                            remove = linuxConsole::remove,
                            diagnose = linuxConsole::diagnose,
                            renderTest = linuxConsole::renderTest,
                            run = linuxConsole::run,
                            stop = linuxConsole::stop,
                            clearLog = linuxConsole::clearLog,
                        )
                    },
                    onBack = goBack,
                )
            }
        },
    )

    if (updateState.dialogOpen) {
        UpdateDialog(
            status = updateState.status,
            onDownload = updates::download,
            onCancelDownload = updates::cancelDownload,
            onDismiss = updates::dismissDialog,
        )
    }
}

@Composable
private fun InstallRoute(viewModel: InstallViewModel, onBack: (() -> Unit)?, onReady: () -> Unit) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val activity = context as? Activity
        // After two refusals Android no longer asks, only its settings can help.
        if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false
        ) {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        }
        viewModel.refresh()
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    InstallScreen(
        state = state,
        actions = InstallActions(
            start = viewModel::start,
            stop = viewModel::stop,
            allowNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            allowBackground = {
                try {
                    context.startActivity(viewModel.backgroundPermissionIntent())
                } catch (_: ActivityNotFoundException) {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            },
            openChat = onReady,
        ),
        onBack = onBack,
    )
}

private fun MutableList<NavKey>.replaceAllWith(key: NavKey) {
    add(key)
    removeAll { it != key }
}
