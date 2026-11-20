package com.garantiavault.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.garantiavault.app.ui.navigation.GarantiaVaultApp
import com.garantiavault.app.ui.theme.GarantiaVaultTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as GarantiaVaultApplication).appContainer
        setContent {
            GarantiaVaultTheme {
                GarantiaVaultApp(container = appContainer)
            }
        }
    }
}
