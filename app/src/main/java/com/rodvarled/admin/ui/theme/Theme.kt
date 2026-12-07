package com.rodvarled.admin.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RodvarPrimary,
    onPrimary = Color.White,
    primaryContainer = RodvarPrimaryContainer,
    onPrimaryContainer = RodvarPrimaryDark,
    secondary = RodvarSecondary,
    onSecondary = Color.White,
    secondaryContainer = RodvarSecondaryContainer,
    onSecondaryContainer = RodvarOnSecondaryContainer,
    tertiary = RodvarAmber,
    onTertiary = Color.White,
    tertiaryContainer = RodvarAmberContainer,
    onTertiaryContainer = RodvarOnAmberContainer,
    error = RodvarRed,
    onError = Color.White,
    errorContainer = RodvarRedContainer,
    onErrorContainer = RodvarOnRedContainer,
    background = RodvarBackground,
    onBackground = RodvarTextPrimary,
    surface = RodvarSurface,
    onSurface = RodvarTextPrimary,
    surfaceVariant = RodvarSurfaceVariant,
    onSurfaceVariant = RodvarTextSecondary,
    outline = RodvarOutline,
    outlineVariant = RodvarOutlineVariant,
    surfaceContainer = RodvarSurface,
    surfaceContainerHigh = RodvarSurfaceVariant,
    surfaceContainerLow = RodvarBackground,
)

// Esquinas grandes y redondas en toda la app.
private val RodvarShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun RodvarTheme(
    darkTheme: Boolean = false, // Forzado a la nueva línea de diseño clara limpia según preferencia explícita
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = RodvarShapes,
        content = content
    )
}
