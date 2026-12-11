package io.github.deskezz_exe.videostudio.ui.devmode

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.ui.components.ReadableColumn
import io.github.deskezz_exe.videostudio.ui.components.SectionHeader
import io.github.deskezz_exe.videostudio.ui.components.StudioTopBar
import io.github.deskezz_exe.videostudio.ui.theme.VideoStudioTheme
import kotlin.math.roundToInt

@Composable
fun DevModeScreen(linux: LinuxConsoleState, linuxActions: LinuxConsoleActions, onBack: () -> Unit) {
    val windowSize = LocalWindowInfo.current.containerSize
    val (widthDp, heightDp) = with(LocalDensity.current) {
        windowSize.width.toDp().value.roundToInt() to windowSize.height.toDp().value.roundToInt()
    }

    Scaffold(
        topBar = { StudioTopBar(title = stringResource(R.string.dev_title), onBack = onBack) },
    ) { padding ->
        ReadableColumn(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.dev_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )

            SectionHeader(stringResource(R.string.dev_section_linux))
            LinuxConsole(
                state = linux,
                actions = linuxActions,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            SectionHeader(stringResource(R.string.dev_section_device))
            InfoRow(R.string.dev_device_model, "${Build.MANUFACTURER} ${Build.MODEL}")
            InfoRow(
                R.string.dev_android_version,
                stringResource(R.string.dev_android_value, Build.VERSION.RELEASE, Build.VERSION.SDK_INT),
            )
            InfoRow(R.string.dev_abi, Build.SUPPORTED_ABIS.joinToString())
            InfoRow(R.string.dev_window, stringResource(R.string.dev_window_value, widthDp, heightDp))
        }
    }
}

@Composable
private fun InfoRow(@StringRes label: Int, value: String) {
    ListItem(supportingContent = { Text(value) }) {
        Text(stringResource(label))
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun DevModePreview() {
    VideoStudioTheme { DevModeScreen(LinuxConsoleState(installed = true), LinuxConsoleActions(), onBack = {}) }
}
