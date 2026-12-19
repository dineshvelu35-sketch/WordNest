@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.wordnest.dailyvocabulary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wordnest.dailyvocabulary.R

/**
 * Type: Alegreya (a book face with calligraphic roots, SIL OFL) for headwords and titles, the way
 * a printed dictionary sets its entries, and Alegreya Sans for everything you read in English.
 * Tamil, Telugu and Hindi use the bundled Noto families. Sizes start larger than Material's
 * defaults (body 17 sp) because many of our readers are past 40; Settings can scale them further.
 */
private fun alegreya(weight: Int, italic: Boolean = false) = Font(
    if (italic) R.font.alegreya_italic_variable else R.font.alegreya_variable,
    weight = FontWeight(weight),
    style = if (italic) FontStyle.Italic else FontStyle.Normal,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight))
)

/** Headwords, titles and big numbers. */
val WordFont = FontFamily(
    alegreya(500), alegreya(700), alegreya(800),
    alegreya(500, italic = true), alegreya(700, italic = true)
)

private val SansFamily = FontFamily(
    Font(R.font.alegreya_sans_regular, FontWeight.Normal),
    Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold),
    Font(R.font.alegreya_sans_bold, FontWeight.SemiBold)
)

private val TamilFamily = FontFamily(
    Font(R.font.noto_sans_tamil_regular, FontWeight.Normal),
    Font(R.font.noto_sans_tamil_bold, FontWeight.Bold)
)
private val TeluguFamily = FontFamily(
    Font(R.font.noto_sans_telugu_regular, FontWeight.Normal),
    Font(R.font.noto_sans_telugu_bold, FontWeight.Bold)
)
private val DevanagariFamily = FontFamily(
    Font(R.font.noto_sans_devanagari_regular, FontWeight.Normal),
    Font(R.font.noto_sans_devanagari_bold, FontWeight.Bold)
)

fun fontFamilyFor(languageCode: String): FontFamily = when (languageCode) {
    "ta" -> TamilFamily
    "te" -> TeluguFamily
    "hi" -> DevanagariFamily
    else -> SansFamily
}

fun wordNestTypography(languageCode: String = "en"): Typography {
    val body = fontFamilyFor(languageCode)
    // Titles stay in Alegreya for English; regional UI titles use the script's own face.
    val title = if (languageCode == "en") WordFont else body
    return Typography(
        displayLarge = TextStyle(fontFamily = WordFont, fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 52.sp, letterSpacing = (-0.01).em),
        displayMedium = TextStyle(fontFamily = WordFont, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp),
        displaySmall = TextStyle(fontFamily = WordFont, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 38.sp),
        headlineLarge = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
        headlineMedium = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp),
        headlineSmall = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 23.sp, lineHeight = 30.sp),
        titleLarge = TextStyle(fontFamily = title, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 29.sp),
        titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp),
        titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
        bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 18.sp, lineHeight = 27.sp),
        bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
        bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
        labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp)
    )
}
