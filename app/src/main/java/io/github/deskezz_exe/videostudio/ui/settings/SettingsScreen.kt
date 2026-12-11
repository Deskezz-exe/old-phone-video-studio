package io.github.deskezz_exe.videostudio.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.deskezz_exe.videostudio.BuildConfig
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.ui.components.ReadableColumn
import io.github.deskezz_exe.videostudio.ui.components.SectionHeader
import io.github.deskezz_exe.videostudio.ui.components.StudioTopBar
import io.github.deskezz_exe.videostudio.ui.devmode.DevModeGate
import io.github.deskezz_exe.videostudio.ui.devmode.DevModeGate.Feedback
import io.github.deskezz_exe.videostudio.ui.theme.VideoStudioTheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    devModeUnlocked: Boolean,
    onDevModeUnlocked: () -> Unit,
    onOpenDevMode: () -> Unit,
    onBack: () -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val uriHandler = LocalUriHandler.current
    val sourceUrl = stringResource(R.string.settings_source_url)
    var versionTaps by rememberSaveable { mutableIntStateOf(0) }

    fun onVersionTap() {
        val result = DevModeGate.onVersionTap(versionTaps, devModeUnlocked)
        versionTaps = result.taps
        if (result.feedback == Feedback.Unlocked) onDevModeUnlocked()
        val message = when (val feedback = result.feedback) {
            Feedback.None -> null
            is Feedback.TapsLeft ->
                resources.getQuantityString(R.plurals.dev_mode_steps_left, feedback.count, feedback.count)
            Feedback.Unlocked -> resources.getString(R.string.dev_mode_unlocked)
            Feedback.AlreadyUnlocked -> resources.getString(R.string.dev_mode_already_unlocked)
        }
        if (message != null) {
            // Replace the previous hint instead of queueing one snackbar per tap.
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    Scaffold(
        topBar = { StudioTopBar(title = stringResource(R.string.settings_title), onBack = onBack) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        ReadableColumn(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            SectionHeader(stringResource(R.string.settings_section_about))
            ListItem(
                supportingContent = { Text(BuildConfig.VERSION_NAME) },
                modifier = Modifier.clickable(onClick = ::onVersionTap),
            ) {
                Text(stringResource(R.string.settings_version))
            }
            ListItem(
                supportingContent = { Text(stringResource(R.string.settings_license_value)) },
            ) {
                Text(stringResource(R.string.settings_license))
            }
            ListItem(
                supportingContent = { Text(sourceUrl) },
                modifier = Modifier.clickable { uriHandler.openUri(sourceUrl) },
            ) {
                Text(stringResource(R.string.settings_source))
            }

            if (devModeUnlocked) {
                SectionHeader(stringResource(R.string.settings_section_developer))
                ListItem(
                    supportingContent = { Text(stringResource(R.string.settings_dev_mode_summary)) },
                    trailingContent = {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    },
                    modifier = Modifier.clickable(onClick = onOpenDevMode),
                ) {
                    Text(stringResource(R.string.settings_dev_mode))
                }
            }
        }
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun SettingsPreview() {
    VideoStudioTheme {
        SettingsScreen(devModeUnlocked = true, onDevModeUnlocked = {}, onOpenDevMode = {}, onBack = {})
    }
}
