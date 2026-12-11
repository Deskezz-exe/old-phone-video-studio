package io.github.deskezz_exe.videostudio.ui.install

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.ui.components.ReadableColumn
import io.github.deskezz_exe.videostudio.ui.components.StubNotice
import io.github.deskezz_exe.videostudio.ui.components.StudioTopBar
import io.github.deskezz_exe.videostudio.ui.theme.VideoStudioTheme

private val installSteps = listOf(
    R.string.install_step_download,
    R.string.install_step_verify,
    R.string.install_step_unpack,
    R.string.install_step_test_render,
)

@Composable
fun InstallScreen(onBack: () -> Unit, onContinue: () -> Unit) {
    Scaffold(
        topBar = { StudioTopBar(title = stringResource(R.string.install_title), onBack = onBack) },
    ) { padding ->
        ReadableColumn(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Text(
                text = stringResource(R.string.install_description),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            ) {
                installSteps.forEachIndexed { index, step ->
                    if (index > 0) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    InstallStepRow(text = step)
                }
            }
            Spacer(Modifier.height(24.dp))
            StubNotice()
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(stringResource(R.string.action_continue))
            }
        }
    }
}

@Composable
private fun InstallStepRow(@StringRes text: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .border(BorderStroke(2.dp, MaterialTheme.colorScheme.outline), CircleShape),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(text), style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            text = stringResource(R.string.install_step_pending),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.outline,
        )
    }
}

@Preview(widthDp = 400, heightDp = 860)
@Composable
private fun InstallPreview() {
    VideoStudioTheme {
        Box(Modifier.fillMaxSize()) { InstallScreen(onBack = {}, onContinue = {}) }
    }
}
