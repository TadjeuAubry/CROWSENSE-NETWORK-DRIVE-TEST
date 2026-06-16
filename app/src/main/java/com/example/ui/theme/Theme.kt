package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DeepBlue,
    secondary = TealCyan,
    tertiary = Amber,
    error = Red,
    background = CosmicSlate,
    surface = SpaceGrey,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = DeepBlue,
    secondary = TealCyan,
    tertiary = Amber,
    error = Red,
    background = Color.White,
    surface = LightAccent,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = DarkSlate,
    onSurface = DarkSlate
)

@Composable
fun CrowdSenseNetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

// Keep MyApplicationTheme for compatibility with generated views/test templates
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // disable dynamic colors to enforce the strict branding color palette
    content: @Composable () -> Unit
) {
    CrowdSenseNetTheme(darkTheme = darkTheme, content = content)
}
