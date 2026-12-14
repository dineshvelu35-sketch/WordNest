package com.wordnest.dailyvocabulary

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.first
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

    /** Word id from a tapped Word-of-the-Day notification, consumed once by the nav root. */
    private val pendingWordId = mutableStateOf<Int?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readOpenWordExtra(intent)
    }

    private fun readOpenWordExtra(intent: Intent?) {
        val id = intent?.getIntExtra(EXTRA_OPEN_WORD_ID, -1) ?: -1
        if (id >= 0) pendingWordId.value = id
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* no-op: reminders simply won't show if this is denied — see NotificationHelper */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        splashScreen.setKeepOnScreenCondition { startDestinationState.value == null }

        readOpenWordExtra(intent)
        maybeRequestNotificationPermission()

        val container = (application as WordNestApp).container
        val viewModelFactory = AppViewModelFactory(container)

        setContent {
            val settings by container.preferencesRepository.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            // Decide the start screen from the value actually stored on disk. `settings` above starts
            // from UserSettings() (onboardingComplete = false) until DataStore answers, so keying this on
            // it picked ONBOARDING on every launch before the saved value arrived.
            LaunchedEffect(Unit) {
                val stored = container.preferencesRepository.settings.first()
                startDestinationState.value =
                    if (stored.onboardingComplete) Destinations.HOME else Destinations.ONBOARDING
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
            // Apply the user's font-size setting on top of the system font scale.
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, settings.fontScale) {
                Density(baseDensity.density, baseDensity.fontScale * settings.fontScale)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                // createConfigurationContext() returns a plain context, so Compose can no longer find the
                // Activity through LocalContext (rememberLauncherForActivityResult / BackHandler crash).
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalDensity provides scaledDensity
            ) {
            WordNestTheme(themeMode = settings.themeMode, reducedAnimations = settings.reducedAnimations, languageCode = settings.languageCode) {
                startDestinationState.value?.let { start ->
                    WordNestAppRoot(
                        viewModelFactory = viewModelFactory,
                        startDestination = start,
                        pendingWordId = pendingWordId.value,
                        onPendingWordConsumed = { pendingWordId.value = null }
                    )
                }
            }
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_WORD_ID = "com.wordnest.dailyvocabulary.OPEN_WORD_ID"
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
