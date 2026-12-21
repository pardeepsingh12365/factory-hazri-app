package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = IndigoSoft,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF312E81),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = EmeraldPresent,
    onTertiary = Color(0xFF022C22),
    error = RoseAbsent,
    onError = Color.White,
    background = SlateDarkBg,
    onBackground = SlateDarkText,
    surface = SlateDarkSurface,
    onSurface = SlateDarkText,
    surfaceVariant = SlateDarkInput,
    onSurfaceVariant = SlateDarkMuted,
    outline = SlateDarkBorder,
    outlineVariant = Color(0xFF1E293B)
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = EmeraldDark,
    onTertiary = Color.White,
    error = RoseDark,
    onError = Color.White,
    background = SlateLightBg,
    onBackground = SlateLightText,
    surface = SlateLightSurface,
    onSurface = SlateLightText,
    surfaceVariant = SlateLightInput,
    onSurfaceVariant = SlateLightMuted,
    outline = SlateLightBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

data class AppSemanticColors(
    val isDark: Boolean,
    val cardBg: Color,
    val cardBorder: Color,
    val inputBg: Color,
    val mutedText: Color,
    val present: Color,
    val absent: Color,
    val doubleShift: Color,
    val halfDay: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    AppSemanticColors(
        isDark = false,
        cardBg = SlateLightCard,
        cardBorder = SlateLightBorder,
        inputBg = SlateLightInput,
        mutedText = SlateLightMuted,
        present = EmeraldPresent,
        absent = RoseAbsent,
        doubleShift = IndigoDouble,
        halfDay = AmberHalf
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FactoryHazriTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semantic = if (darkTheme) {
        AppSemanticColors(
            isDark = true,
            cardBg = SlateDarkCard,
            cardBorder = SlateDarkBorder,
            inputBg = SlateDarkInput,
            mutedText = SlateDarkMuted,
            present = EmeraldPresent,
            absent = RoseAbsent,
            doubleShift = IndigoSoft,
            halfDay = AmberHalf
        )
    } else {
        AppSemanticColors(
            isDark = false,
            cardBg = SlateLightCard,
            cardBorder = SlateLightBorder,
            inputBg = SlateLightInput,
            mutedText = SlateLightMuted,
            present = EmeraldPresent,
            absent = RoseAbsent,
            doubleShift = IndigoDouble,
            halfDay = AmberHalf
        )
    }

    CompositionLocalProvider(LocalSemanticColors provides semantic) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
