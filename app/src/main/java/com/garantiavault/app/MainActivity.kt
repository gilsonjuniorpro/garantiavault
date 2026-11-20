package com.garantiavault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.garantiavault.app.domain.model.ThemeMode
import com.garantiavault.app.ui.navigation.GarantiaVaultApp
import com.garantiavault.app.ui.theme.GarantiaVaultTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as GarantiaVaultApplication).appContainer
        setContent {
            val prefs by appContainer.preferencesRepository.preferences.collectAsStateWithLifecycle()
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            GarantiaVaultTheme(darkTheme = darkTheme) {
                GarantiaVaultApp(container = appContainer)
            }
        }
    }
}
