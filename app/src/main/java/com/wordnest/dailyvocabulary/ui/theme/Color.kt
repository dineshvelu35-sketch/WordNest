package com.wordnest.dailyvocabulary.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette — section 18 of the master spec. Every value here is an
// explicit token; nothing in this app derives color from Android's dynamic
// Material You palette, which is what section 21 requires (no surprise
// recoloring when the user's wallpaper or system theme changes).
val BrandPrimary = Color(0xFF635BFF) // Royal Purple
val BrandSecondary = Color(0xFF14B8A6) // Emerald Teal
val BrandAccent = Color(0xFFF59E0B) // Amber Gold
val BrandSuccess = Color(0xFF22C55E)
val BrandError = Color(0xFFEF4444)

val LightBackground = Color(0xFFF5F6FF)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7E7FB)
val LightOnBackground = Color(0xFF101426)

val DarkBackground = Color(0xFF101426)
val DarkCard = Color(0xFF1C2239)
val DarkSurfaceVariant = Color(0xFF262C47)
val DarkOnBackground = Color(0xFFF5F6FF)

val OnBrandColor = Color(0xFFFFFFFF) // text/icon color on top of primary/secondary/error fills
val OnAccentColor = Color(0xFF101426) // amber is light, so dark text reads better on it
