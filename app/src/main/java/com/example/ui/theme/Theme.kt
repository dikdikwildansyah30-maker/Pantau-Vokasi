package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PantauLightColorScheme = lightColorScheme(
    primary = NavyDeep,
    onPrimary = PureWhite,
    primaryContainer = CyanContainerLight,
    onPrimaryContainer = NavyDeep,
    secondary = TealVibrant,
    onSecondary = PureWhite,
    secondaryContainer = TealContainerLight,
    onSecondaryContainer = Color(0xFF0F4C46),
    tertiary = CyanElectric,
    onTertiary = PureWhite,
    tertiaryContainer = CyanContainerLight,
    onTertiaryContainer = Color(0xFF073B5C),
    background = SlateBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = PureWhite,
    onSurface = TextPrimaryLight,
    surfaceVariant = SlateSurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = SlateOutlineLight,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainerLight,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val PantauDarkColorScheme = darkColorScheme(
    primary = TealLuminous,
    onPrimary = NavyMidnight,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealLuminous,
    secondary = CyanGlow,
    onSecondary = NavyMidnight,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = CyanGlow,
    tertiary = CyanGlow,
    onTertiary = NavyMidnight,
    tertiaryContainer = NavyCardDark,
    onTertiaryContainer = TextPrimaryDark,
    background = NavyMidnight,
    onBackground = TextPrimaryDark,
    surface = NavySurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCardDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = NavyBorderDark,
    error = CrimsonError,
    onError = PureWhite,
    errorContainer = CrimsonContainerDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

val PantauShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PantauVokasiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PantauDarkColorScheme else PantauLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PantauTypography,
        shapes = PantauShapes,
        content = content
    )
}
