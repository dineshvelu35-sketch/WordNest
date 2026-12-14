package com.wordnest.dailyvocabulary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordnest.dailyvocabulary.data.prefs.UserSettings
import com.wordnest.dailyvocabulary.ui.AppViewModelFactory
import com.wordnest.dailyvocabulary.ui.navigation.Destinations
import com.wordnest.dailyvocabulary.ui.navigation.WordNestAppRoot
import com.wordnest.dailyvocabulary.ui.theme.WordNestTheme

class MainActivity : ComponentActivity() {

    /** A plain Compose [androidx.compose.runtime.MutableState], not a raw
     *  `var` — the splash screen's keep-on-screen condition below reads it
     *  from outside normal recomposition, and Compose's state holder is safe
     *  to read from anywhere, unlike an unsynchronized field. */
    private val startDestinationState = mutableStateOf<String?>(null)

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op: reminders simply won't show if this is denied — see NotificationHelper */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splashScreen.setKeepOnScreenCondition { startDestinationState.value == null }

        maybeRequestNotificationPermission()

        val container = (application as WordNestApp).container
        val viewModelFactory = AppViewModelFactory(container)

        setContent {
            val settings by container.preferencesRepository.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            LaunchedEffect(settings.onboardingComplete) {
                if (startDestinationState.value == null) {
                    startDestinationState.value =
                        if (settings.onboardingComplete) Destinations.HOME else Destinations.ONBOARDING
                }
            }

            // In-app language switching without a restart: stringResource() reads
            // from LocalContext, so provide a context configured for the chosen
            // locale. Untranslated keys fall back to English via Android resources.
            val baseContext = LocalContext.current
            val localizedContext = remember(settings.languageCode, baseContext) {
                val config = Configuration(baseContext.resources.configuration)
                config.setLocale(Locale(settings.languageCode))
                baseContext.createConfigurationContext(config)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration
            ) {
            WordNestTheme(themeMode = settings.themeMode, reducedAnimations = settings.reducedAnimations) {
                startDestinationState.value?.let { start ->
                    WordNestAppRoot(viewModelFactory = viewModelFactory, startDestination = start)
                }
            }
            }
        }
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
