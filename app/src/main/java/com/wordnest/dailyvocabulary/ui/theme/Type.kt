package com.wordnest.dailyvocabulary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * TODO(fonts): section 18 asks for Poppins (English) and Noto Sans Tamil/
 * Telugu/Devanagari (regional scripts). This sandbox has no network access to
 * download those .ttf files, so [FontFamily.Default] is used everywhere for
 * now — Android already ships a system Noto fallback for Tamil/Telugu/
 * Devanagari, so regional text still renders correctly, just not in the
 * exact bundled typeface.
 *
 * To finish this: download Poppins (fonts.google.com/specimen/Poppins) and
 * Noto Sans Tamil/Telugu/Devanagari, drop the .ttf files into
 * app/src/main/res/font/, replace FontFamily.Default below with
 * FontFamily(Font(R.font.poppins_regular), Font(R.font.poppins_medium, FontWeight.Medium), ...),
 * and consider a per-language FontFamily chosen in ui/theme/Theme.kt based on
 * the active UserSettings.languageCode so each script gets its matching font.
 */
private val WordNestFontFamily = FontFamily.Default

val WordNestTypography = Typography(
    displayLarge = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = WordNestFontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp)
)
