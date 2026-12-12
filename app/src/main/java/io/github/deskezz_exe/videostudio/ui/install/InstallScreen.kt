package io.github.deskezz_exe.videostudio.ui.install

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.format.Formatter
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.install.DeviceCheck
import io.github.deskezz_exe.videostudio.install.InstallFailure
import io.github.deskezz_exe.videostudio.install.InstallState
import io.github.deskezz_exe.videostudio.install.InstallStep
import io.github.deskezz_exe.videostudio.ui.components.ReadableColumn
import io.github.deskezz_exe.videostudio.ui.components.SectionHeader
import io.github.deskezz_exe.videostudio.ui.components.StudioTopBar
import io.github.deskezz_exe.videostudio.ui.theme.VideoStudioTheme

data class InstallActions(
    val start: () -> Unit = {},
    val stop: () -> Unit = {},
    val allowNotifications: () -> Unit = {},
    val allowBackground: () -> Unit = {},
    val openChat: () -> Unit = {},
)

@Composable
fun InstallScreen(state: InstallUiState, actions: InstallActions, onBack: (() -> Unit)?) {
    Scaffold(
        topBar = { StudioTopBar(title = stringResource(R.string.install_title), onBack = onBack) },
    ) { padding ->
        ReadableColumn(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            when (val install = state.install) {
                is InstallState.Idle -> Preparation(state, install, actions)
                is InstallState.Running -> Progress(install, actions)
                is InstallState.Failed -> Failure(install, actions)
                InstallState.Installed -> Done(actions)
            }
        }
    }
}

@Composable
private fun ColumnScope.Preparation(state: InstallUiState, install: InstallState.Idle, actions: InstallActions) {
    Text(
        text = stringResource(R.string.install_description, fileSize(state.downloadSize)),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SectionHeader(stringResource(R.string.install_section_device))
    DeviceCard(state.device)

    SectionHeader(stringResource(R.string.install_section_permissions))
    RowsCard {
        PermissionRow(
            title = R.string.install_permission_notifications,
            why = R.string.install_permission_notifications_why,
            allowed = state.notificationsAllowed,
            onAllow = actions.allowNotifications,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        PermissionRow(
            title = R.string.install_permission_battery,
            why = R.string.install_permission_battery_why,
            allowed = state.backgroundAllowed,
            onAllow = actions.allowBackground,
        )
    }

    Spacer(Modifier.height(24.dp))
    val resuming = install.downloaded > 0
    if (resuming) {
        Text(
            text = stringResource(R.string.install_resume_note, fileSize(install.downloaded)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))
    }
    MainButton(
        text = if (resuming) R.string.install_resume else R.string.install_start,
        onClick = actions.start,
        enabled = state.device.passed,
    )
}

@Composable
private fun DeviceCard(device: DeviceCheck) = RowsCard {
    CheckRow(
        title = R.string.install_device_processor,
        passed = device.arm64,
        value = stringResource(
            if (device.arm64) R.string.install_device_processor_ok else R.string.install_device_processor_bad,
        ),
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    val memory = fileSize(device.memory)
    CheckRow(
        title = R.string.install_device_memory,
        passed = device.enoughMemory,
        value = if (device.enoughMemory) memory else stringResource(R.string.install_device_memory_bad, memory),
    )
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    val space = fileSize(device.freeSpace)
    CheckRow(
        title = R.string.install_device_space,
        passed = device.enoughSpace,
        value = if (device.enoughSpace) {
            space
        } else {
            stringResource(R.string.install_device_space_bad, space, fileSize(device.requiredSpace))
        },
    )
}

@Composable
private fun ColumnScope.Progress(state: InstallState.Running, actions: InstallActions) {
    Text(
        text = stringResource(R.string.install_keep_open),
        style = MaterialTheme.typography.headlineSmall,
    )
    Text(
        text = stringResource(R.string.install_keep_open_why),
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(32.dp))
    Text(
        text = stringResource(R.string.install_percent, (state.fraction * 100).toInt()),
        style = MaterialTheme.typography.displayMedium,
        color = MaterialTheme.colorScheme.primary,
    )
    Spacer(Modifier.height(8.dp))
    LinearProgressIndicator(progress = { state.fraction }, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    Text(
        // Always takes a line, so that the steps below do not jump.
        text = progressDetails(state),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(24.dp))
    StepsCard(current = state.step, failed = false)
    Spacer(Modifier.height(24.dp))
    OutlinedButton(onClick = actions.stop, modifier = Modifier.align(Alignment.CenterHorizontally)) {
        Text(stringResource(R.string.install_pause))
    }
}

@Composable
private fun progressDetails(state: InstallState.Running): String {
    if (state.waitingForNetwork) return stringResource(R.string.install_waiting_for_network)
    if (state.step != InstallStep.Download) return stringResource(state.step.title)
    return listOfNotNull(
        stringResource(R.string.install_download_amount, fileSize(state.done), fileSize(state.total)),
        state.bytesPerSecond?.let { stringResource(R.string.install_download_speed, fileSize(it)) },
        state.secondsLeft?.let {
            if (it < 60) {
                stringResource(R.string.install_time_left_seconds)
            } else {
                stringResource(R.string.install_time_left_minutes, (it + 59) / 60)
            }
        },
    ).joinToString(" · ")
}

@Composable
private fun ColumnScope.Failure(state: InstallState.Failed, actions: InstallActions) {
    val context = LocalContext.current
    Text(
        text = stringResource(R.string.install_failed_title),
        style = MaterialTheme.typography.headlineSmall,
        color = MaterialTheme.colorScheme.error,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(
            when (state.reason) {
                InstallFailure.NoSpace -> R.string.install_failed_space
                InstallFailure.Corrupt -> R.string.install_failed_corrupt
                InstallFailure.Unavailable -> R.string.install_failed_unavailable
                InstallFailure.ToolsDoNotStart -> R.string.install_failed_tools
                InstallFailure.Unknown -> R.string.install_failed_unknown
            },
        ),
        style = MaterialTheme.typography.bodyLarge,
    )
    Spacer(Modifier.height(24.dp))
    StepsCard(current = state.step, failed = true)
    Spacer(Modifier.height(24.dp))
    MainButton(text = R.string.install_retry, onClick = actions.start)
    TextButton(
        onClick = { context.copy("${state.step}, ${state.reason}\n${state.details}") },
        modifier = Modifier.align(Alignment.CenterHorizontally),
    ) {
        Text(stringResource(R.string.install_copy_details))
    }
}

@Composable
private fun ColumnScope.Done(actions: InstallActions) {
    Text(
        text = stringResource(R.string.install_done_title),
        style = MaterialTheme.typography.headlineSmall,
    )
    Spacer(Modifier.height(24.dp))
    StepsCard(current = null, failed = false)
    Spacer(Modifier.height(24.dp))
    MainButton(text = R.string.install_open_chat, onClick = actions.openChat)
}

/** The steps with those before [current] ticked off; all of them if it is null. */
@Composable
private fun StepsCard(current: InstallStep?, failed: Boolean) = RowsCard {
    InstallStep.entries.forEachIndexed { index, step ->
        if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                current == null || step < current -> StatusIcon(passed = true)
                step > current -> Box(
                    Modifier
                        .size(20.dp)
                        .border(BorderStroke(2.dp, MaterialTheme.colorScheme.outline), CircleShape),
                )
                failed -> StatusIcon(passed = false)
                else -> CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            Text(text = stringResource(step.title), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun RowsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}

@Composable
private fun CheckRow(@StringRes title: Int, passed: Boolean, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusIcon(passed)
        TitleAndText(title, value, Modifier.weight(1f))
    }
}

@Composable
private fun PermissionRow(@StringRes title: Int, @StringRes why: Int, allowed: Boolean, onAllow: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndText(title, stringResource(why), Modifier.weight(1f))
        if (allowed) {
            StatusIcon(passed = true)
        } else {
            OutlinedButton(onClick = onAllow) { Text(stringResource(R.string.install_permission_allow)) }
        }
    }
}

@Composable
private fun TitleAndText(@StringRes title: Int, text: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = stringResource(title), style = MaterialTheme.typography.bodyLarge)
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun StatusIcon(passed: Boolean) {
    Icon(
        imageVector = if (passed) Icons.Filled.Check else Icons.Filled.Close,
        contentDescription = null,
        tint = if (passed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun MainButton(@StringRes text: Int, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(stringResource(text))
    }
}

@Composable
private fun fileSize(bytes: Long): String = Formatter.formatShortFileSize(LocalContext.current, bytes)

private fun Context.copy(text: String) =
    getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(text, text))

private val previewState = InstallUiState(
    install = InstallState.Idle(),
    device = DeviceCheck(arm64 = true, memory = 7_600_000_000, freeSpace = 4_100_000_000, requiredSpace = 6_000_000_000),
    downloadSize = 560_000_000,
    notificationsAllowed = false,
)

@Preview(name = "Preparation", widthDp = 400, heightDp = 860)
@Composable
private fun PreparationPreview() {
    VideoStudioTheme { InstallScreen(previewState, InstallActions(), onBack = {}) }
}

@Preview(name = "Progress", widthDp = 400, heightDp = 860)
@Composable
private fun ProgressPreview() {
    val running = InstallState.Running(InstallStep.Download, 210_000_000, 560_000_000, 6_400_000)
    VideoStudioTheme {
        Box(Modifier.fillMaxSize()) { InstallScreen(previewState.copy(install = running), InstallActions(), onBack = null) }
    }
}
