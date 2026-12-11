package io.github.deskezz_exe.videostudio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import io.github.deskezz_exe.videostudio.ui.install.InstallScreen
import io.github.deskezz_exe.videostudio.ui.navigation.Route
import io.github.deskezz_exe.videostudio.ui.onboarding.OnboardingScreen
import io.github.deskezz_exe.videostudio.ui.settings.SettingsScreen
import io.github.deskezz_exe.videostudio.ui.update.UpdateDialog
import io.github.deskezz_exe.videostudio.update.UpdateViewModel

@Composable
fun VideoStudioApp(
    updates: UpdateViewModel = viewModel(),
    linuxConsole: LinuxConsoleViewModel = viewModel(),
) {
    val updateState by updates.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(Route.Onboarding)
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
                InstallScreen(
                    onBack = goBack,
                    // Once the environment is ready there is nothing to go back to.
                    onContinue = { backStack.replaceAllWith(Route.Chat) },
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
                DevModeScreen(
                    linux = linux,
                    linuxActions = remember(linuxConsole) {
                        LinuxConsoleActions(
                            install = linuxConsole::install,
                            remove = linuxConsole::remove,
                            diagnose = linuxConsole::diagnose,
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

private fun MutableList<NavKey>.replaceAllWith(key: NavKey) {
    add(key)
    removeAll { it != key }
}
