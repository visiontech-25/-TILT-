package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val TiltQuestColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = DeepNavy,
    primaryContainer = CardNavy,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = PureWhite,
    secondaryContainer = NeonMagentaDim,
    onSecondaryContainer = PureWhite,
    tertiary = NeonGold,
    onTertiary = DeepNavy,
    background = DeepNavy,
    onBackground = IceWhite,
    surface = ElevatedNavy,
    onSurface = IceWhite,
    surfaceVariant = CardNavy,
    onSurfaceVariant = MutedSteel,
    outline = BorderNavy,
    outlineVariant = DimSlate,
    error = NeonMagenta,
    onError = PureWhite,
)

private val TiltQuestShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TiltQuestTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TiltQuestColorScheme,
        typography = TiltQuestTypography,
        shapes = TiltQuestShapes,
        content = content,
    )
}
