package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.ThemeMode

private val SalisLightColorScheme = lightColorScheme(
    primary = SalisBlue,
    onPrimary = Color.White,
    primaryContainer = SalisBlueContainerLight,
    onPrimaryContainer = SalisBlueOnContainerLight,
    secondary = OtpAccent,
    onSecondary = Color.White,
    secondaryContainer = OtpContainerLight,
    onSecondaryContainer = OtpAccent,
    tertiary = VaultIndigo,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightCardSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightCardSurface,
    surfaceContainerLow = LightCardSurface,
    surfaceContainer = LightCardSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    outline = LightDivider,
    outlineVariant = LightDivider,
    error = SpamAccent,
    onError = Color.White,
    errorContainer = SpamContainerLight,
    onErrorContainer = SpamAccent
)

private val SalisAmoledDarkColorScheme = darkColorScheme(
    primary = SalisBlueDark,
    onPrimary = Color.White,
    primaryContainer = SalisBlueContainerDark,
    onPrimaryContainer = SalisBlueOnContainerDark,
    secondary = OtpAccent,
    onSecondary = Color.White,
    secondaryContainer = OtpContainerDark,
    onSecondaryContainer = Color(0xFF7BE8D6),
    tertiary = VaultIndigo,
    onTertiary = Color.White,
    background = AmoledBackground,
    onBackground = AmoledTextPrimary,
    surface = AmoledCardSurface,
    onSurface = AmoledTextPrimary,
    surfaceVariant = AmoledSurfaceHigh,
    onSurfaceVariant = AmoledTextSecondary,
    surfaceContainerLowest = AmoledBackground,
    surfaceContainerLow = AmoledCardSurface,
    surfaceContainer = AmoledCardSurface,
    surfaceContainerHigh = AmoledSurfaceHigh,
    outline = AmoledDivider,
    outlineVariant = AmoledDivider,
    error = SpamAccent,
    onError = Color.White,
    errorContainer = SpamContainerDark,
    onErrorContainer = Color(0xFFFFB4AB)
)

val SalisShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SalisSmsTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.AMOLED -> true
    }
    val colorScheme = if (isDark) SalisAmoledDarkColorScheme else SalisLightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !isDark
                isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SalisTypography,
        shapes = SalisShapes,
        content = content
    )
}
