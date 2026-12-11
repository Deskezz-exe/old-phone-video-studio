package io.github.deskezz_exe.videostudio.ui.devmode

import android.content.ClipData
import android.content.ClipboardManager
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.linux.InstallProgress

/** What the Linux section of developer mode can ask for. */
data class LinuxConsoleActions(
    val install: () -> Unit = {},
    val remove: () -> Unit = {},
    val diagnose: () -> Unit = {},
    val run: (String) -> Unit = {},
    val stop: () -> Unit = {},
    val clearLog: () -> Unit = {},
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinuxConsole(state: LinuxConsoleState, actions: LinuxConsoleActions, modifier: Modifier = Modifier) {
    val idle = state.task == null
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = statusText(state), style = MaterialTheme.typography.bodyLarge)
        Progress(state)

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.installed) {
                Button(onClick = actions.diagnose, enabled = idle) {
                    Text(stringResource(R.string.dev_linux_diagnose))
                }
                OutlinedButton(onClick = actions.remove, enabled = idle) {
                    Text(stringResource(R.string.dev_linux_remove))
                }
            } else {
                Button(onClick = actions.install, enabled = idle) {
                    Text(stringResource(R.string.dev_linux_install))
                }
                OutlinedButton(onClick = actions.diagnose, enabled = idle) {
                    Text(stringResource(R.string.dev_linux_diagnose))
                }
            }
            if (!idle) {
                OutlinedButton(onClick = actions.stop) { Text(stringResource(R.string.dev_linux_stop)) }
            }
        }

        CommandField(enabled = idle && state.installed, onRun = actions.run)
        LogView(state.log)
        LogActions(log = state.log, onClear = actions.clearLog)
    }
}

@Composable
private fun statusText(state: LinuxConsoleState): String {
    val context = LocalContext.current
    return when (val progress = state.progress) {
        is InstallProgress.Downloading -> stringResource(
            R.string.dev_linux_downloading,
            Formatter.formatShortFileSize(context, progress.received),
            if (progress.total > 0) Formatter.formatShortFileSize(context, progress.total) else "?",
        )
        is InstallProgress.Unpacking ->
            stringResource(R.string.dev_linux_unpacking, progress.done, progress.total)
        null -> stringResource(
            when {
                state.task != null -> R.string.dev_linux_busy
                state.installed -> R.string.dev_linux_installed
                else -> R.string.dev_linux_not_installed
            },
        )
    }
}

@Composable
private fun Progress(state: LinuxConsoleState) {
    if (state.task == null) return
    val fraction = when (val progress = state.progress) {
        is InstallProgress.Downloading ->
            if (progress.total > 0) progress.received.toFloat() / progress.total else null
        is InstallProgress.Unpacking -> progress.done.toFloat() / progress.total
        null -> null
    }
    if (fraction != null) {
        LinearProgressIndicator(progress = { fraction.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun CommandField(enabled: Boolean, onRun: (String) -> Unit) {
    var command by rememberSaveable { mutableStateOf("cat /etc/os-release; uname -m") }
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            enabled = enabled,
            singleLine = true,
            label = { Text(stringResource(R.string.dev_linux_command)) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = { onRun(command) }),
            modifier = Modifier.weight(1f),
        )
        Button(onClick = { onRun(command) }, enabled = enabled && command.isNotBlank()) {
            Text(stringResource(R.string.dev_linux_run))
        }
    }
}

@Composable
private fun LogView(log: List<String>) {
    val listState = rememberLazyListState()
    LaunchedEffect(log) {
        if (log.isNotEmpty()) listState.scrollToItem(log.lastIndex)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        if (log.isEmpty()) {
            Text(
                text = stringResource(R.string.dev_linux_log_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(12.dp),
            )
        } else {
            LazyColumn(state = listState, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                items(log) { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun LogActions(log: List<String>, onClear: () -> Unit) {
    val context = LocalContext.current
    val label = stringResource(R.string.dev_linux_log)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(
            onClick = {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText(label, log.joinToString("\n")))
            },
            enabled = log.isNotEmpty(),
        ) {
            Text(stringResource(R.string.dev_linux_copy_log))
        }
        TextButton(onClick = onClear, enabled = log.isNotEmpty()) {
            Text(stringResource(R.string.dev_linux_clear_log))
        }
    }
}
