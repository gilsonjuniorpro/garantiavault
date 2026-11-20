package com.garantiavault.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.garantiavault.app.GarantiaVaultApplication
import com.garantiavault.app.MainActivity
import com.garantiavault.app.data.network.LatencyMode
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardAndNavigationUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun configureInstantLatency() {
        val app = composeRule.activity.application as GarantiaVaultApplication
        app.appContainer.networkSimulator.setLatencyMode(LatencyMode.INSTANT)
        app.appContainer.networkSimulator.setSimulateNextError(false)
    }

    @Test
    fun displaysDashboardKpisAndNavigatesAcrossTopLevelTabsAndSecondaryScreens() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Patrimônio Protegido", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("Patrimônio Protegido", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Atenção Imediata").assertIsDisplayed()

        // Navigate to Meus Bens tab
        composeRule.onNodeWithText("Meus Bens").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("MacBook Air M3", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("MacBook Air M3", substring = true).assertIsDisplayed()

        // Navigate to Manutenções tab
        composeRule.onNodeWithText("Manutenções").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Atrasadas", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodesWithText("Atrasadas", substring = true).onFirst().assertIsDisplayed()

        // Open Insights from TopAppBar
        composeRule.onNodeWithContentDescription("Análises e TCO").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Custo Total de Propriedade (TCO)", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Custo Total de Propriedade (TCO)", substring = true).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Voltar").performClick()

        // Open Settings from TopAppBar
        composeRule.onNodeWithContentDescription("Configurações").performClick()
        composeRule.onNodeWithText("Aparência").assertIsDisplayed()
    }
}
