package com.wordnest.dailyvocabulary.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.wordnest.dailyvocabulary.di.AppContainer

/** The app's single dependency container, for small composables (share, translation, logo)
 *  that would otherwise need a ViewModel just to reach one repository. */
val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("LocalAppContainer is provided by MainActivity")
}
