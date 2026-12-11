package io.github.deskezz_exe.videostudio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Orange taken from the logo. */
val BrandOrange = Color(0xFFFD740A)

/** Amber from the highlight of the logo gradient. */
val BrandAmber = Color(0xFFFFB000)

/** Near-black background of the logo. */
val BrandBackground = Color(0xFF121212)

private val OnDark = Color(0xFFEDE6E1)

private val StudioColorScheme = darkColorScheme(
    primary = BrandOrange,
    onPrimary = Color(0xFF1A0B00),
    primaryContainer = Color(0xFF5C2A00),
    onPrimaryContainer = Color(0xFFFFDCC7),
    inversePrimary = Color(0xFF9A4500),
    secondary = BrandAmber,
    onSecondary = Color(0xFF261A00),
    secondaryContainer = Color(0xFF4A3500),
    onSecondaryContainer = Color(0xFFFFDF9E),
    tertiary = Color(0xFFFFB68C),
    onTertiary = Color(0xFF331200),
    tertiaryContainer = Color(0xFF4D2A14),
    onTertiaryContainer = Color(0xFFFFDBC9),
    background = BrandBackground,
    onBackground = OnDark,
    surface = BrandBackground,
    onSurface = OnDark,
    surfaceVariant = Color(0xFF2B2623),
    onSurfaceVariant = Color(0xFFD6C3B8),
    surfaceTint = BrandOrange,
    inverseSurface = OnDark,
    inverseOnSurface = Color(0xFF2B2623),
    outline = Color(0xFF9E8D83),
    outlineVariant = Color(0xFF4F4540),
    surfaceDim = BrandBackground,
    surfaceBright = Color(0xFF383838),
    surfaceContainerLowest = Color(0xFF0D0D0D),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF282828),
    surfaceContainerHighest = Color(0xFF333333),
)

/** The studio has a single dark look that matches the logo; dynamic colours are intentionally off. */
@Composable
fun VideoStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioColorScheme,
        content = content,
    )
}
