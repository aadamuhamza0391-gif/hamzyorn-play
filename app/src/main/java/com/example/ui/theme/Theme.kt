package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val HamzyornDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color(0xFF031824),
    primaryContainer = Color(0xFF003B57),
    onPrimaryContainer = Color(0xFFA6EEFF),
    secondary = CobaltVolt,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF122D5C),
    onSecondaryContainer = Color(0xFFBFD7FF),
    tertiary = NeonMint,
    onTertiary = Color(0xFF022117),
    tertiaryContainer = Color(0xFF073B2C),
    onTertiaryContainer = Color(0xFF9DF7DA),
    error = CoralError,
    onError = Color(0xFF2B030B),
    errorContainer = Color(0xFF541422),
    onErrorContainer = Color(0xFFFFD9DF),
    background = VoidNavy,
    onBackground = DarkTextPrimary,
    surface = ObsidianSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = CardSlate,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = VoidNavy,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = CardSlate,
    surfaceContainerHigh = ElevatedSlate,
    surfaceContainerHighest = HighestSlate,
    outline = DarkOutline,
    outlineVariant = DarkOutlineSubtle
)

private val HamzyornLightColorScheme = lightColorScheme(
    primary = ArcticPrimary,
    onPrimary = Color.White,
    primaryContainer = ArcticPrimaryContainer,
    onPrimaryContainer = Color(0xFF002B4A),
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF102A6B),
    tertiary = Color(0xFF059669),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF033B2A),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF5A0B0B),
    background = ArcticBg,
    onBackground = ArcticTextPrimary,
    surface = ArcticSurface,
    onSurface = ArcticTextPrimary,
    surfaceVariant = ArcticSurfaceVariant,
    onSurfaceVariant = ArcticTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7FAFF),
    surfaceContainer = ArcticSurface,
    surfaceContainerHigh = ArcticSurfaceVariant,
    surfaceContainerHighest = ArcticHigh,
    outline = ArcticOutline,
    outlineVariant = Color(0xFFD7E2F2)
)

val HamzyornShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HamzyornPlayTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HamzyornDarkColorScheme else HamzyornLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme, view) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HamzyornTypography,
        shapes = HamzyornShapes,
        content = content
    )
}
