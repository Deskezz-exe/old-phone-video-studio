package io.github.deskezz_exe.videostudio.ui.update

import android.content.ActivityNotFoundException
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.update.ApkInstaller
import io.github.deskezz_exe.videostudio.update.UpdateStatus
import io.github.deskezz_exe.videostudio.update.UpdateStatus.DownloadFailed.Reason

/** Shows the update flow (offer, download progress, install, errors) as one dialog. */
@Composable
fun UpdateDialog(
    status: UpdateStatus,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    when (status) {
        is UpdateStatus.Available -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_available_title, status.update.version.toString())) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = status.update.notes.ifBlank { stringResource(R.string.update_no_notes) },
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                    Text(
                        text = stringResource(
                            R.string.update_size,
                            Formatter.formatShortFileSize(context, status.update.apk.size),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = { TextButton(onClick = onDownload) { Text(stringResource(R.string.update_action_update)) } },
            dismissButton = {
                Row {
                    if (status.update.pageUrl.isNotBlank()) {
                        TextButton(onClick = { uriHandler.openUri(status.update.pageUrl) }) {
                            Text(stringResource(R.string.update_action_open_release))
                        }
                    }
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_later)) }
                }
            },
        )

        is UpdateStatus.Downloading -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_downloading_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (status.total > 0) {
                        LinearProgressIndicator(
                            progress = { status.received.toFloat() / status.total },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            stringResource(
                                R.string.update_downloading_progress,
                                (status.received * 100 / status.total).toInt(),
                                Formatter.formatShortFileSize(context, status.received),
                                Formatter.formatShortFileSize(context, status.total),
                            ),
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_hide)) } },
            dismissButton = {
                TextButton(onClick = onCancelDownload) { Text(stringResource(R.string.update_action_cancel)) }
            },
        )

        is UpdateStatus.Downloaded -> {
            // The permission can only change in system settings, so re-read it whenever we come back.
            var canInstall by remember { mutableStateOf(ApkInstaller.canInstall(context)) }
            var installerMissing by remember { mutableStateOf(false) }
            LifecycleResumeEffect(Unit) {
                canInstall = ApkInstaller.canInstall(context)
                onPauseOrDispose { }
            }
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.update_ready_title)) },
                text = {
                    val text = when {
                        installerMissing -> R.string.update_installer_missing
                        canInstall -> R.string.update_ready_body
                        else -> R.string.update_permission_body
                    }
                    Text(stringResource(text, status.update.version.toString()))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            val intent = if (canInstall) {
                                ApkInstaller.installIntent(context, status.apk)
                            } else {
                                ApkInstaller.permissionSettingsIntent(context)
                            }
                            try {
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                installerMissing = true
                            }
                        },
                    ) {
                        Text(
                            stringResource(
                                if (canInstall) R.string.update_action_install else R.string.update_action_open_settings,
                            ),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_later)) }
                },
            )
        }

        is UpdateStatus.DownloadFailed -> AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(R.string.update_failed_title)) },
            text = {
                Text(
                    stringResource(
                        when (status.reason) {
                            Reason.Network -> R.string.update_failed_network
                            Reason.Checksum -> R.string.update_failed_checksum
                            Reason.WrongPackage -> R.string.update_failed_package
                        },
                    ),
                )
            },
            confirmButton = { TextButton(onClick = onDownload) { Text(stringResource(R.string.update_action_retry)) } },
            dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_action_close)) } },
        )

        UpdateStatus.Idle, UpdateStatus.Checking, UpdateStatus.UpToDate, UpdateStatus.CheckFailed -> Unit
    }
}
