package io.github.deskezz_exe.videostudio.ui.onboarding

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import io.github.deskezz_exe.videostudio.R
import io.github.deskezz_exe.videostudio.ui.theme.VideoStudioTheme

private val introPoints = listOf(
    R.string.onboarding_point_chat,
    R.string.onboarding_point_local,
    R.string.onboarding_point_gallery,
)

@Composable
fun OnboardingScreen(onStart: () -> Unit) {
    Scaffold { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Tablets and phones in landscape: logo on the left, text on the right.
            val sideBySide = maxWidth >= 600.dp && maxWidth > maxHeight
            val logoSize = if (sideBySide) min(maxHeight * 0.6f, 360.dp) else min(maxWidth * 0.55f, 240.dp)
            if (sideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 48.dp, vertical = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Logo(modifier = Modifier.size(logoSize))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 520.dp)
                            .verticalScroll(rememberScrollState()),
                    ) {
                        Intro(onStart = onStart, centered = false)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Logo(modifier = Modifier.size(logoSize))
                    Spacer(Modifier.height(32.dp))
                    Column(modifier = Modifier.widthIn(max = 520.dp)) {
                        Intro(onStart = onStart, centered = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Logo(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_full),
        contentDescription = null,
        modifier = modifier,
    )
}

@Composable
private fun Intro(onStart: () -> Unit, centered: Boolean) {
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start
    Text(
        text = stringResource(R.string.app_name),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = textAlign,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = stringResource(R.string.onboarding_tagline),
        style = MaterialTheme.typography.titleMedium,
        textAlign = textAlign,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(24.dp))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        introPoints.forEach { IntroPoint(it) }
    }
    Spacer(Modifier.height(32.dp))
    Button(
        onClick = onStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
    ) {
        Text(stringResource(R.string.onboarding_start))
    }
}

@Composable
private fun IntroPoint(@StringRes text: Int) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 7.dp)
                .size(8.dp),
        ) {}
        Text(
            text = stringResource(text),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(name = "Phone", widthDp = 400, heightDp = 860)
@Preview(name = "Tablet landscape", widthDp = 1280, heightDp = 800)
@Composable
private fun OnboardingPreview() {
    VideoStudioTheme { OnboardingScreen(onStart = {}) }
}
