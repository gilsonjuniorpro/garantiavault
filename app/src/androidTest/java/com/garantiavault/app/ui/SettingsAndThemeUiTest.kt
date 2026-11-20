package com.garantiavault.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.garantiavault.app.GarantiaVaultApplication
import com.garantiavault.app.MainActivity
import com.garantiavault.app.domain.model.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsAndThemeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun switchesThemeAlertWindowAndOpensWarrantySimulator() {
        val app = composeRule.activity.application as GarantiaVaultApplication

        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.onNodeWithText("Aparência").assertIsDisplayed()

        // Switch theme to Dark and back to System
        composeRule.onNodeWithText("Escuro").performClick()
        assertEquals(ThemeMode.DARK, app.appContainer.preferencesRepository.preferences.value.themeMode)

        composeRule.onNodeWithText("Sistema").performClick()
        assertEquals(ThemeMode.SYSTEM, app.appContainer.preferencesRepository.preferences.value.themeMode)

        // Change alert window to 60 days
        composeRule.onNodeWithText("60 dias").performClick()
        assertEquals(60, app.appContainer.preferencesRepository.preferences.value.warrantyAlertDays)

        // Open Warranty Simulator bottom sheet
        composeRule.onNodeWithText("Abrir Simulador de Garantia (CDC)").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Simulador de Garantia")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Simulador de Garantia").assertIsDisplayed()
    }
}
