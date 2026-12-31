package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = NyartRosePrimary,
    onPrimary = NyartOnRosePrimary,
    primaryContainer = NyartRoseContainer,
    onPrimaryContainer = NyartOnRoseContainer,
    secondary = NyartLilacSecondary,
    onSecondary = NyartOnLilacSecondary,
    secondaryContainer = NyartLilacContainer,
    onSecondaryContainer = NyartOnLilacContainer,
    tertiary = NyartMintTertiary,
    onTertiary = NyartOnMintTertiary,
    tertiaryContainer = NyartMintContainer,
    onTertiaryContainer = NyartOnMintContainer,
    background = NyartLightBackground,
    onBackground = NyartLightOnBackground,
    surface = NyartLightSurface,
    onSurface = NyartLightOnSurface,
    surfaceVariant = NyartLightSurfaceVariant,
    onSurfaceVariant = NyartLightOnSurfaceVariant,
    surfaceContainer = NyartLightSurfaceContainer,
    surfaceContainerHigh = NyartLightSurfaceContainerHigh,
    outline = NyartLightOutline,
    outlineVariant = NyartLightOutlineVariant,
    error = NyartErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = NyartRosePrimaryDark,
    onPrimary = NyartOnRosePrimaryDark,
    primaryContainer = NyartRoseContainerDark,
    onPrimaryContainer = NyartOnRoseContainerDark,
    secondary = NyartLilacSecondaryDark,
    onSecondary = NyartOnLilacSecondaryDark,
    secondaryContainer = NyartLilacContainerDark,
    onSecondaryContainer = NyartOnLilacContainerDark,
    tertiary = NyartMintTertiaryDark,
    onTertiary = NyartOnMintTertiaryDark,
    tertiaryContainer = NyartMintContainerDark,
    onTertiaryContainer = NyartOnMintContainerDark,
    background = NyartDarkBackground,
    onBackground = NyartDarkOnBackground,
    surface = NyartDarkSurface,
    onSurface = NyartDarkOnSurface,
    surfaceVariant = NyartDarkSurfaceVariant,
    onSurfaceVariant = NyartDarkOnSurfaceVariant,
    surfaceContainer = NyartDarkSurfaceContainer,
    surfaceContainerHigh = NyartDarkSurfaceContainerHigh,
    outline = NyartDarkOutline,
    outlineVariant = NyartDarkOutlineVariant,
    error = NyartErrorDark
)

val NyartShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun NyartTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = NyartShapes,
        content = content
    )
}
