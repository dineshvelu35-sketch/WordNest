package com.wordnest.dailyvocabulary

import android.Manifest
import android.app.UiModeManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wordnest.dailyvocabulary.data.prefs.ThemeMode
import com.wordnest.dailyvocabulary.data.prefs.UserSettings
import com.wordnest.dailyvocabulary.ui.AppViewModelFactory
import com.wordnest.dailyvocabulary.ui.LocalAppContainer
import com.wordnest.dailyvocabulary.ui.navigation.Destinations
import com.wordnest.dailyvocabulary.ui.navigation.WordNestAppRoot
import com.wordnest.dailyvocabulary.ui.theme.WordNestTheme
import com.wordnest.dailyvocabulary.ui.theme.colorSchemeFor
import com.wordnest.dailyvocabulary.ui.theme.resolveDark
import kotlinx.coroutines.flow.first
import java.util.Locale

class MainActivity : ComponentActivity() {

    /** Read by the splash screen's keep-on-screen condition, so it is Compose state, not a var. */
    private val startDestinationState = mutableStateOf<String?>(null)

    /** Word id from a tapped Word-of-the-Day notification, consumed once by the nav root. */
    private val pendingWordId = mutableStateOf<Int?>(null)

    /** Last dark/light value applied to the system bars, so they are only restyled on a change. */
    private var appliedDark: Boolean? = null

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
    ) { /* reminders simply stay silent if this is denied, see NotificationHelper */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // The app draws its own Light and Dark themes; never let the phone invert them.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.decorView.isForceDarkAllowed = false
        splashScreen.setKeepOnScreenCondition { startDestinationState.value == null }
        readOpenWordExtra(intent)

        val container = (application as WordNestApp).container
        val viewModelFactory = AppViewModelFactory(container)

        setContent {
            val settings by container.preferencesRepository.settings
                .collectAsStateWithLifecycle(initialValue = UserSettings())

            LaunchedEffect(Unit) {
                val stored = container.preferencesRepository.settings.first()
                applyAppNightMode(stored.themeMode)
                startDestinationState.value =
                    if (stored.onboardingComplete) Destinations.HOME else Destinations.ONBOARDING
                // Ask for notifications only once the person has seen what the app is for.
                if (stored.onboardingComplete) maybeRequestNotificationPermission()
            }

            // The phone's own dark mode, read before we override the configuration below.
            val systemDark = isSystemInDarkTheme()
            val dark = resolveDark(settings.themeMode, systemDark)

            LaunchedEffect(settings.themeMode) { applyAppNightMode(settings.themeMode) }
            // Picking Tamil, Telugu or Hindi (onboarding or Settings) fetches that translation pack once.
            LaunchedEffect(settings.languageCode) {
                // Translations are bundled with the app: copy the chosen language in, no download.
                if (settings.languageCode != "en") container.translationRepository.ensureBundled(settings.languageCode)
            }
            LaunchedEffect(dark) { styleSystemBars(dark) }

            // In-app language switching without a restart: stringResource() reads from LocalContext,
            // so provide a context configured for the chosen locale. The same configuration also
            // carries the app's own light/dark choice, so nothing below can see the phone's dark
            // mode when the person picked Light (the cause of the "inverted" screens).
            val baseContext = LocalContext.current
            val localizedContext = remember(settings.languageCode, baseContext, dark) {
                val config = Configuration(baseContext.resources.configuration)
                config.setLocale(Locale(settings.languageCode))
                config.uiMode = (config.uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or
                    (if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO)
                baseContext.createConfigurationContext(config)
            }
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, settings.fontScale) {
                Density(baseDensity.density, baseDensity.fontScale * settings.fontScale)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                // createConfigurationContext() returns a plain context, so Compose can no longer
                // find the Activity through LocalContext (launchers / BackHandler need these).
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalDensity provides scaledDensity,
                LocalAppContainer provides container
            ) {
                WordNestTheme(
                    themeMode = settings.themeMode,
                    reducedAnimations = settings.reducedAnimations,
                    languageCode = settings.languageCode,
                    systemDark = systemDark
                ) {
                    startDestinationState.value?.let { start ->
                        WordNestAppRoot(
                            viewModelFactory = viewModelFactory,
                            startDestination = start,
                            pendingWordId = pendingWordId.value,
                            onPendingWordConsumed = { pendingWordId.value = null },
                            onOnboardingFinished = { maybeRequestNotificationPermission() }
                        )
                    }
                }
            }
        }
    }

    /**
     * Tells Android which night mode this app uses (Android 12+). The window background, splash
     * screen and any manufacturer "dark mode for apps" then follow the app's own setting instead
     * of the phone's. The activity handles uiMode changes itself (see the manifest), so this does
     * not restart it.
     */
    private fun applyAppNightMode(mode: ThemeMode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val manager = getSystemService(UiModeManager::class.java) ?: return
        val wanted = when (mode) {
            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
            ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
        }
        runCatching { manager.setApplicationNightMode(wanted) }
    }

    /** Status and navigation bar icons dark on the light theme, light on the dark theme. */
    private fun styleSystemBars(dark: Boolean) {
        if (appliedDark == dark) return
        appliedDark = dark
        val transparent = android.graphics.Color.TRANSPARENT
        val style = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
        window.setBackgroundDrawable(ColorDrawable(colorSchemeFor(dark).background.toArgb()))
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    companion object {
        const val EXTRA_OPEN_WORD_ID = "com.wordnest.dailyvocabulary.OPEN_WORD_ID"
    }
}
