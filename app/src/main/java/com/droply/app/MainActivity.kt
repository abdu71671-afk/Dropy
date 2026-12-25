package com.droply.app

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.fragment.app.FragmentActivity
import com.droply.app.data.local.prefs.UserPreferences
import com.droply.app.domain.model.ThemeMode
import com.droply.app.ui.navigation.DroplyNavGraph
import com.droply.app.ui.theme.DroplyTheme
import java.util.Locale

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as DroplyApplication

        setContent {
            val userPrefs by app.preferencesRepository.preferences.collectAsState(
                initial = UserPreferences()
            )
            val onboardingCompleted by app.preferencesRepository.onboardingCompleted.collectAsState()

            val useDarkTheme = when (userPrefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            val targetLocale = remember(userPrefs.languageCode) {
                if (userPrefs.languageCode.startsWith("en", ignoreCase = true)) {
                    Locale.ENGLISH
                } else {
                    Locale("ar", "EG")
                }
            }
            val layoutDirection = if (userPrefs.languageCode.startsWith("en", ignoreCase = true)) {
                LayoutDirection.Ltr
            } else {
                LayoutDirection.Rtl
            }

            val baseContext = LocalContext.current
            val baseDensity = LocalDensity.current
            val localizedContext = remember(baseContext, targetLocale) {
                createLocalizedContext(baseContext, targetLocale)
            }
            val scaledDensity = remember(baseDensity, userPrefs.fontScale) {
                Density(
                    density = baseDensity.density,
                    fontScale = baseDensity.fontScale * userPrefs.fontScale
                )
            }

            val preservedResultOwner = androidx.activity.compose.LocalActivityResultRegistryOwner.current
            val preservedBackOwner = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
            val extraLocals = buildList<androidx.compose.runtime.ProvidedValue<*>> {
                if (preservedResultOwner != null) add(androidx.activity.compose.LocalActivityResultRegistryOwner provides preservedResultOwner)
                if (preservedBackOwner != null) add(androidx.activity.compose.LocalOnBackPressedDispatcherOwner provides preservedBackOwner)
            }.toTypedArray()
            CompositionLocalProvider(
                *extraLocals,

                LocalContext provides localizedContext,
                LocalLayoutDirection provides layoutDirection,
                LocalDensity provides scaledDensity
            ) {
                DroplyTheme(darkTheme = useDarkTheme) {
                    val resolvedOnboarding = onboardingCompleted
                    if (resolvedOnboarding == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                        )
                    } else {
                        DroplyNavGraph(
                            database = app.database,
                            repository = app.dropRepository,
                            preferencesRepository = app.preferencesRepository,
                            backupExportUseCase = app.backupExportUseCase,
                            backupImportUseCase = app.backupImportUseCase,
                            userPreferences = userPrefs,
                            onboardingCompleted = resolvedOnboarding
                        )
                    }
                }
            }
        }
    }

    private fun createLocalizedContext(base: Context, locale: Locale): Context {
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return base.createConfigurationContext(config)
    }
}
