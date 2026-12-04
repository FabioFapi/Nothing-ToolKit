/**
 * Typography: Doto (dot-matrix, SIL OFL 1.1, variable weight and roundness) for displays, numbers and
 * titles, the system sans-serif for text, and monospace uppercase labels.
 */
package com.rix.nothingtoolkit.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rix.nothingtoolkit.core.ui.R

val DotoFamily = FontFamily(
    dotoFont(FontWeight.SemiBold, 600),
    dotoFont(FontWeight.Bold, 700),
    dotoFont(FontWeight.Black, 900),
)

private fun dotoFont(weight: FontWeight, value: Int) = Font(
    resId = R.font.doto,
    weight = weight,
    variationSettings = FontVariation.Settings(
        FontVariation.weight(value),
        FontVariation.Setting("ROND", 100f),
    ),
)

val MonoFamily = FontFamily.Monospace

private val Dot = TextStyle(fontFamily = DotoFamily, fontWeight = FontWeight.Black)
private val Sans = TextStyle(fontFamily = FontFamily.Default)
private val Mono = TextStyle(fontFamily = MonoFamily, letterSpacing = 0.12.em)

val NothingTypography = Typography(
    displayLarge = Dot.copy(fontSize = 64.sp, lineHeight = 64.sp, letterSpacing = 0.02.em),
    displayMedium = Dot.copy(fontSize = 48.sp, lineHeight = 50.sp, letterSpacing = 0.02.em),
    displaySmall = Dot.copy(fontSize = 36.sp, lineHeight = 40.sp),
    headlineLarge = Dot.copy(fontSize = 32.sp, lineHeight = 36.sp),
    headlineMedium = Dot.copy(fontSize = 28.sp, lineHeight = 32.sp),
    headlineSmall = Dot.copy(fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = Sans.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = Sans.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    titleSmall = Sans.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = Sans.copy(fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = Sans.copy(fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = Sans.copy(fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = Mono.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
    labelMedium = Mono.copy(fontSize = 11.sp, lineHeight = 14.sp),
    labelSmall = Mono.copy(fontSize = 10.sp, lineHeight = 12.sp),
)
