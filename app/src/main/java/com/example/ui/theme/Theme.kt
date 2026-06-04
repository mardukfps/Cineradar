package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = RosePrimary,
    secondary = PurpleAccent,
    tertiary = GoldRating,
    background = ObsidianBg,
    surface = CardSurface,
    onBackground = WhiteTextHeading,
    onSurface = WhiteTextHeading,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = GrayTextBody
)

private val LightColorScheme = lightColorScheme(
    primary = RosePrimary,
    secondary = PurpleAccent,
    tertiary = GoldRating,
    background = WhiteTextHeading,
    surface = WhiteTextHeading,
    onBackground = ObsidianBg,
    onSurface = ObsidianBg,
    surfaceVariant = GrayTextBody,
    onSurfaceVariant = ObsidianBg
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force premium dark theme by default for cinematic view
    dynamicColor: Boolean = false, // Use our handcrafted cinematic colors for absolute identity
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
