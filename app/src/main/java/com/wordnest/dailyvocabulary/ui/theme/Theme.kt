package com.wordnest.dailyvocabulary.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.wordnest.dailyvocabulary.data.prefs.ThemeMode

// Every slot is set on purpose. Leaving any to Material's defaults is what made parts of the app
// show the stock purple-grey tones (and look "inverted") next to our own colours.
private val WordNestLightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = VioletTint,
    onPrimaryContainer = VioletOnTint,
    inversePrimary = VioletLightText,
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = TealTint,
    onSecondaryContainer = TealOnTint,
    tertiary = Plum,
    onTertiary = Color.White,
    tertiaryContainer = PlumTint,
    onTertiaryContainer = Color(0xFF3A0A5C),
    background = Paper,
    onBackground = Ink,
    surface = Paper,
    onSurface = Ink,
    surfaceVariant = PaperShade,
    onSurfaceVariant = InkSoft,
    surfaceTint = Violet,
    inverseSurface = Ink,
    inverseOnSurface = Paper,
    error = Brick,
    onError = Color.White,
    errorContainer = Color(0xFFFCE4E1),
    onErrorContainer = Color(0xFF5F1410),
    outline = Color(0xFFCFC6B8),
    outlineVariant = PaperLine,
    scrim = Color.Black,
    surfaceBright = PaperCard,
    surfaceDim = PaperShade,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperCard,
    surfaceContainer = PaperCard,
    surfaceContainerHigh = PaperShade,
    surfaceContainerHighest = Color(0xFFEDE6DB)
)

private val WordNestDarkColors = darkColorScheme(
    primary = VioletLightText,
    onPrimary = Color(0xFF250A6E),
    primaryContainer = VioletDeepTint,
    onPrimaryContainer = Color(0xFFEBE0FF),
    inversePrimary = Violet,
    secondary = Mint,
    onSecondary = Color(0xFF00382A),
    secondaryContainer = MintDeep,
    onSecondaryContainer = LogoPageLight,
    tertiary = Orchid,
    onTertiary = Color(0xFF3D0B5E),
    tertiaryContainer = Color(0xFF5A2380),
    onTertiaryContainer = Color(0xFFF6E3FF),
    background = Night,
    onBackground = Moon,
    surface = Night,
    onSurface = Moon,
    surfaceVariant = NightRaised,
    onSurfaceVariant = MoonSoft,
    surfaceTint = VioletLightText,
    inverseSurface = Moon,
    inverseOnSurface = Night,
    error = Coral,
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF4A4A4F),
    outlineVariant = NightLine,
    scrim = Color.Black,
    surfaceBright = NightRaised,
    surfaceDim = Night,
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = NightCard,
    surfaceContainer = NightCard,
    surfaceContainerHigh = NightRaised,
    surfaceContainerHighest = Color(0xFF2A2A2D)
)

/** True when the app (not the phone) is currently dark. Screens and the logo read this. */
val LocalIsDark = staticCompositionLocalOf { false }

/** Correct-answer colour for the current theme. */
val MaterialTheme.success: Color
    @Composable get() = if (LocalIsDark.current) SuccessDark else Success

/** Settings > Reduce animations. */
val LocalReducedAnimations = compositionLocalOf { false }

fun resolveDark(themeMode: ThemeMode, systemDark: Boolean): Boolean = when (themeMode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> systemDark
}

fun colorSchemeFor(dark: Boolean): ColorScheme = if (dark) WordNestDarkColors else WordNestLightColors

@Composable
fun WordNestTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    reducedAnimations: Boolean = false,
    languageCode: String = "en",
    systemDark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Only "Follow system" looks at the phone's dark mode. Light means light even when the phone
    // is dark, and Dark means dark even when the phone is light.
    val dark = resolveDark(themeMode, systemDark)
    CompositionLocalProvider(
        LocalReducedAnimations provides reducedAnimations,
        LocalIsDark provides dark
    ) {
        KeepOwnColours()
        MaterialTheme(
            colorScheme = colorSchemeFor(dark),
            typography = remember(languageCode) { wordNestTypography(languageCode) },
            content = content
        )
    }
}

/**
 * Stops a phone's own "dark mode for all apps" from colour-inverting this window. Some phones
 * (several Android skins) darken any app that looks light, which turned WordNest's Light theme
 * brown and muddy. Called for the main window and inside every dialog, since each dialog is a
 * window of its own.
 */
@Composable
fun KeepOwnColours() {
    val view = androidx.compose.ui.platform.LocalView.current
    androidx.compose.runtime.SideEffect {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            view.isForceDarkAllowed = false
            view.rootView.isForceDarkAllowed = false
        }
    }
}
