package io.github.deskezz_exe.videostudio.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Every screen of the app. Keys are serializable so the back stack survives process death. */
@Serializable
sealed interface Route : NavKey {
    @Serializable
    data object Onboarding : Route

    @Serializable
    data object Install : Route

    @Serializable
    data object Chat : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object DevMode : Route
}
