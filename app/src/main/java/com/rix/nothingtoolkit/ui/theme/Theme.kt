/**
 * Nothing-style Material 3 Expressive theme: monochrome palettes with a single red accent, or
 * Material You dynamic colours; rounded shapes; expressive motion. Also provides the accent colour
 * ([LocalAccent]) and the capsule palette ([LocalCapsuleColors]).
 */
package com.rix.nothingtoolkit.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object NColors {
    val Black = Color(0xFF000000)
    val Gray950 = Color(0xFF0B0B0B)
    val Gray900 = Color(0xFF141414)
    val Gray800 = Color(0xFF1E1E1E)
    val Gray700 = Color(0xFF2C2C2C)
    val Gray500 = Color(0xFF6E6E6E)
    val Gray400 = Color(0xFF8C8C8C)
    val Gray300 = Color(0xFFA8A8A8)
    val Gray100 = Color(0xFFE8E8E8)
    val Gray50 = Color(0xFFF3F3F3)
    val White = Color(0xFFFFFFFF)

    val Red = Color(0xFFD71921)
}

private val NothingDark = darkColorScheme(
    primary = NColors.White,
    onPrimary = NColors.Black,
    primaryContainer = NColors.Gray800,
    onPrimaryContainer = NColors.White,
    inversePrimary = NColors.Black,
    secondary = NColors.Gray300,
    onSecondary = NColors.Black,
    secondaryContainer = NColors.Gray700,
    onSecondaryContainer = NColors.White,
    tertiary = NColors.Red,
    onTertiary = NColors.White,
    tertiaryContainer = NColors.Red,
    onTertiaryContainer = NColors.White,
    background = NColors.Black,
    onBackground = NColors.White,
    surface = NColors.Black,
    onSurface = NColors.White,
    surfaceVariant = NColors.Gray800,
    onSurfaceVariant = NColors.Gray300,
    surfaceTint = NColors.Black,
    inverseSurface = NColors.White,
    inverseOnSurface = NColors.Black,
    surfaceBright = NColors.Gray700,
    surfaceDim = NColors.Black,
    surfaceContainerLowest = NColors.Black,
    surfaceContainerLow = NColors.Gray950,
    surfaceContainer = NColors.Gray900,
    surfaceContainerHigh = NColors.Gray800,
    surfaceContainerHighest = NColors.Gray700,
    outline = NColors.Gray500,
    outlineVariant = NColors.Gray700,
    error = NColors.Red,
    onError = NColors.White,
    errorContainer = NColors.Red,
    onErrorContainer = NColors.White,
    scrim = NColors.Black,
)

private val NothingLight = lightColorScheme(
    primary = NColors.Black,
    onPrimary = NColors.White,
    primaryContainer = NColors.Gray100,
    onPrimaryContainer = NColors.Black,
    inversePrimary = NColors.White,
    secondary = NColors.Gray500,
    onSecondary = NColors.White,
    secondaryContainer = NColors.Gray100,
    onSecondaryContainer = NColors.Black,
    tertiary = NColors.Red,
    onTertiary = NColors.White,
    tertiaryContainer = NColors.Red,
    onTertiaryContainer = NColors.White,
    background = NColors.Gray50,
    onBackground = NColors.Black,
    surface = NColors.Gray50,
    onSurface = NColors.Black,
    surfaceVariant = NColors.Gray100,
    onSurfaceVariant = NColors.Gray500,
    surfaceTint = NColors.White,
    inverseSurface = NColors.Black,
    inverseOnSurface = NColors.White,
    surfaceBright = NColors.White,
    surfaceDim = NColors.Gray100,
    surfaceContainerLowest = NColors.White,
    surfaceContainerLow = NColors.White,
    surfaceContainer = NColors.White,
    surfaceContainerHigh = NColors.Gray100,
    surfaceContainerHighest = NColors.Gray100,
    outline = NColors.Gray300,
    outlineVariant = NColors.Gray100,
    error = NColors.Red,
    onError = NColors.White,
    errorContainer = NColors.Red,
    onErrorContainer = NColors.White,
    scrim = NColors.Black,
)

val NothingShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

data class Accent(val color: Color, val onColor: Color)

val LocalAccent = staticCompositionLocalOf { Accent(NColors.Red, NColors.White) }

data class CapsuleColors(
    val container: Color,
    val content: Color,
    val contentVariant: Color,
    val muted: Color,
    val outline: Color,
    val track: Color,
    val field: Color,
    val primary: Color,
    val onPrimary: Color,
) {
    companion object {
        val Nothing = CapsuleColors(
            container = NColors.Black,
            content = NColors.White,
            contentVariant = NColors.Gray300,
            muted = NColors.Gray400,
            outline = NColors.Gray700,
            track = NColors.Gray700,
            field = NColors.Gray900,
            primary = NColors.White,
            onPrimary = NColors.Black,
        )

        fun from(scheme: ColorScheme) = CapsuleColors(
            container = scheme.surfaceContainerHigh,
            content = scheme.onSurface,
            contentVariant = scheme.onSurfaceVariant,
            muted = scheme.onSurfaceVariant,
            outline = scheme.outlineVariant,
            track = scheme.outlineVariant,
            field = scheme.surfaceContainerHighest,
            primary = scheme.primary,
            onPrimary = scheme.onPrimary,
        )
    }
}

val LocalCapsuleColors = staticCompositionLocalOf { CapsuleColors.Nothing }

@Composable
fun NothingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && darkTheme -> dynamicDarkColorScheme(context)
        dynamicColor -> dynamicLightColorScheme(context)
        darkTheme -> NothingDark
        else -> NothingLight
    }
    val accent = if (dynamicColor) Accent(scheme.primary, scheme.onPrimary) else Accent(NColors.Red, NColors.White)
    val capsule = if (dynamicColor) CapsuleColors.from(scheme) else CapsuleColors.Nothing
    CompositionLocalProvider(LocalAccent provides accent, LocalCapsuleColors provides capsule) {
        MaterialExpressiveTheme(
            colorScheme = scheme,
            motionScheme = MotionScheme.expressive(),
            shapes = NothingShapes,
            typography = NothingTypography,
            content = content,
        )
    }
}
