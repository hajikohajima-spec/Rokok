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

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

private val LightColorScheme = lightColorScheme(
    primary = EucalyptusDeep,
    onPrimary = Color.White,
    primaryContainer = SeafoamMist,
    onPrimaryContainer = EucalyptusDark,
    secondary = BotanicalSage,
    onSecondary = Color.White,
    secondaryContainer = SageWash,
    onSecondaryContainer = ForestInk,
    tertiary = DawnAmber,
    onTertiary = Color.White,
    tertiaryContainer = DawnAmberContainer,
    onTertiaryContainer = Color(0xFF3E260B),
    error = SoftTerracotta,
    onError = Color.White,
    errorContainer = SoftTerracottaContainer,
    onErrorContainer = Color(0xFF4D1B17),
    background = LinenBackground,
    onBackground = ForestInk,
    surface = CrispSurface,
    onSurface = ForestInk,
    surfaceVariant = SoftCardSurface,
    onSurfaceVariant = MutedForestInk,
    surfaceContainerLowest = CrispSurface,
    surfaceContainerLow = Color(0xFFF0F4F1),
    surfaceContainer = SoftCardSurface,
    surfaceContainerHigh = CardContainerHigh,
    surfaceContainerHighest = Color(0xFFD9E4DE),
    outline = OutlineSage,
    outlineVariant = OutlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = LuminousSeafoam,
    onPrimary = DeepInk,
    primaryContainer = DeepCanopyContainer,
    onPrimaryContainer = MistWhiteInk,
    secondary = SoftNightSage,
    onSecondary = DeepInk,
    secondaryContainer = NightSageContainer,
    onSecondaryContainer = MistWhiteInk,
    tertiary = WarmChampagne,
    onTertiary = Color(0xFF3B2409),
    tertiaryContainer = NightAmberContainer,
    onTertiaryContainer = Color(0xFFFFE5C2),
    error = NightCoral,
    onError = Color(0xFF4A1814),
    errorContainer = NightCoralContainer,
    onErrorContainer = Color(0xFFFFDBD7),
    background = NightPineBackground,
    onBackground = MistWhiteInk,
    surface = NightPineSurface,
    onSurface = MistWhiteInk,
    surfaceVariant = NightPineSurfaceLow,
    onSurfaceVariant = NightMutedInk,
    surfaceContainerLowest = NightPineBackground,
    surfaceContainerLow = NightPineSurface,
    surfaceContainer = NightPineSurfaceLow,
    surfaceContainerHigh = NightPineSurfaceHigh,
    surfaceContainerHighest = Color(0xFF2B413B),
    outline = NightOutline,
    outlineVariant = Color(0xFF22342F)
)

val ClearLeafShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ClearLeafTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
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
        typography = ClearLeafTypography,
        shapes = ClearLeafShapes,
        content = content
    )
}
