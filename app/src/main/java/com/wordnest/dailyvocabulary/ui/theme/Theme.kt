package com.wordnest.dailyvocabulary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import com.wordnest.dailyvocabulary.data.prefs.ThemeMode

private val WordNestLightColors = lightColorScheme(
    primary = BrandPrimary,
    onPrimary = OnBrandColor,
    secondary = BrandSecondary,
    onSecondary = OnBrandColor,
    tertiary = BrandAccent,
    onTertiary = OnAccentColor,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnBackground,
    error = BrandError,
    onError = OnBrandColor
)

private val WordNestDarkColors = darkColorScheme(
    primary = BrandPrimary,
    onPrimary = OnBrandColor,
    secondary = BrandSecondary,
    onSecondary = OnBrandColor,
    tertiary = BrandAccent,
    onTertiary = OnAccentColor,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkCard,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnBackground,
    error = BrandError,
    onError = OnBrandColor
)

/** The color to use for "success" states (correct answer, streak kept, etc).
 *  Material3's ColorScheme has no built-in "success" slot, and section 18
 *  calls for one explicit color used consistently, so it's exposed here
 *  rather than improvised per-screen. */
val MaterialTheme.success: Color
    @Composable get() = BrandSuccess

/** Screens that animate (flashcard flips, badge celebrations, ...) read this
 *  instead of hard-coding animation durations, so Settings > Reduce
 *  animations (section 18) has one place to take effect everywhere. */
val LocalReducedAnimations = compositionLocalOf { false }

@Composable
fun WordNestTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    reducedAnimations: Boolean = false,
    languageCode: String = "en",
    content: @Composable () -> Unit
) {
    // Deliberately NOT using dynamicLightColorScheme/dynamicDarkColorScheme —
    // section 21 requires the app to keep its own designed theme rather than
    // reflecting the device wallpaper or system Force Dark behaviour, and to
    // only follow the system light/dark setting when the user has explicitly
    // chosen "System Default".
    val useDarkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDarkTheme) WordNestDarkColors else WordNestLightColors

    CompositionLocalProvider(LocalReducedAnimations provides reducedAnimations) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = remember(languageCode) { wordNestTypography(languageCode) },
            content = content
        )
    }
}
