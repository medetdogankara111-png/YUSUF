package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.preferences.ThemeMode

@Immutable
data class StickyNotePalette(
    val colors: List<Color>,
    val inkColor: Color,
    val subtleInkColor: Color,
    val successColor: Color,
    val errorColor: Color,
    val warningColor: Color
) {
    fun colorFor(index: Int): Color {
        if (colors.isEmpty()) return Color.Yellow
        val safeIdx = ((index % colors.size) + colors.size) % colors.size
        return colors[safeIdx]
    }
}

val LocalStickyNotePalette = staticCompositionLocalOf {
    StickyNotePalette(
        colors = listOf(
            StickyYellowLight,
            StickyLavenderLight,
            StickyPinkLight,
            StickyBlueLight,
            StickyMintLight
        ),
        inkColor = InkTextPrimary,
        subtleInkColor = InkTextSecondary,
        successColor = SageTertiary,
        errorColor = CoralSecondary,
        warningColor = Color(0xFFD9822B)
    )
}

private val WordNoteLightColorScheme = lightColorScheme(
    primary = DeepInkPrimary,
    onPrimary = OnDeepInk,
    primaryContainer = DeepInkContainer,
    onPrimaryContainer = OnDeepInkContainer,
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = CoralContainer,
    onSecondaryContainer = OnCoralContainer,
    tertiary = SageTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = WarmPaperBackground,
    onBackground = InkTextPrimary,
    surface = WarmSurface,
    onSurface = InkTextPrimary,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkTextSecondary,
    outline = WarmOutline
)

private val WordNoteDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = OnDarkPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = OnDarkPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = Color(0xFF47180E),
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = OnDarkSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = Color(0xFF073826),
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = OnDarkTertiaryContainer,
    background = DarkDeskBackground,
    onBackground = DarkTextPrimary,
    surface = DarkDeskSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkDeskSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDeskOutline
)

private val WordNoteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WordNoteTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (isDark) WordNoteDarkColorScheme else WordNoteLightColorScheme
    val stickyPalette = if (isDark) {
        StickyNotePalette(
            colors = listOf(
                StickyYellowDark,
                StickyLavenderDark,
                StickyPinkDark,
                StickyBlueDark,
                StickyMintDark
            ),
            inkColor = DarkTextPrimary,
            subtleInkColor = DarkTextSecondary,
            successColor = DarkTertiary,
            errorColor = DarkSecondary,
            warningColor = Color(0xFFF3B562)
        )
    } else {
        StickyNotePalette(
            colors = listOf(
                StickyYellowLight,
                StickyLavenderLight,
                StickyPinkLight,
                StickyBlueLight,
                StickyMintLight
            ),
            inkColor = InkTextPrimary,
            subtleInkColor = InkTextSecondary,
            successColor = SageTertiary,
            errorColor = CoralSecondary,
            warningColor = Color(0xFFD9822B)
        )
    }

    CompositionLocalProvider(LocalStickyNotePalette provides stickyPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WordNoteTypography,
            shapes = WordNoteShapes,
            content = content
        )
    }
}
