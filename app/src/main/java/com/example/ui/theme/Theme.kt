package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KkLightColorScheme = lightColorScheme(
    primary = KkOrangePrimary,
    onPrimary = KkPureWhite,
    primaryContainer = KkOrangeSoftContainer,
    onPrimaryContainer = KkOrangeDeep,
    secondary = KkOrangeBright,
    onSecondary = KkPureWhite,
    secondaryContainer = KkCreamSurface,
    onSecondaryContainer = KkEspressoInk,
    tertiary = KkVegGreen,
    onTertiary = KkPureWhite,
    background = KkCreamBackground,
    onBackground = KkEspressoInk,
    surface = KkPureWhite,
    onSurface = KkEspressoInk,
    surfaceVariant = KkCreamSurface,
    onSurfaceVariant = KkMutedBrown,
    outline = KkOutlineWarm,
    outlineVariant = KkOutlineSubtle,
    error = KkNonVegRed,
    onError = KkPureWhite,
    errorContainer = KkNonVegRedBg,
    onErrorContainer = KkNonVegRed,
)

private val KkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun KkFoodsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KkLightColorScheme,
        typography = KkTypography,
        shapes = KkShapes,
        content = content,
    )
}
