package com.garantiavault.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.garantiavault.app.GarantiaVaultApplication
import com.garantiavault.app.MainActivity
import com.garantiavault.app.data.network.LatencyMode
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DemoModeUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetSimulator() {
        val app = composeRule.activity.application as GarantiaVaultApplication
        app.appContainer.networkSimulator.setLatencyMode(LatencyMode.NORMAL)
        app.appContainer.networkSimulator.setSimulateNextError(false)
    }

    @Test
    fun opensDemoModeSheetChangesLatencyAndResetsDemoData() {
        val app = composeRule.activity.application as GarantiaVaultApplication

        composeRule.onNodeWithContentDescription("Modo Demo").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Latência Simulada")
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Modo Demo").assertIsDisplayed()
        composeRule.onNodeWithText("0ms (Sem)").performClick()
        assertEquals(LatencyMode.INSTANT, app.appContainer.networkSimulator.config.value.latencyMode)

        composeRule.onNodeWithText("Resetar Dados de Exemplo").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Dados de exemplo restaurados", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
    }
}
