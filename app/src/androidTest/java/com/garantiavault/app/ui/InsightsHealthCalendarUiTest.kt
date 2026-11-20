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
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InsightsHealthCalendarUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun resetState() {
        val app = composeRule.activity.application as GarantiaVaultApplication
        app.appContainer.networkSimulator.setLatencyMode(LatencyMode.INSTANT)
        app.appContainer.networkSimulator.setSimulateNextError(false)
        runBlocking { app.appContainer.assetRepository.resetDemoData() }
        app.appContainer.notifyDataChanged()
    }

    @Test
    fun opensCalendarAgendaAndFiltersByInsuranceAndInsightsScreen() {
        // Open Calendar Agenda from TopAppBar
        composeRule.onNodeWithContentDescription("Agenda do Cofre").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Agenda do Cofre")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Agenda do Cofre").assertIsDisplayed()

        // Filter by Seguro chip (first match is the FilterChip)
        composeRule.onAllNodesWithText("Seguro").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Porto Seguro", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Porto Seguro", substring = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Voltar").performClick()

        // Open Insights & TCO
        composeRule.onNodeWithContentDescription("Análises e TCO").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Previsão de Manutenções")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Previsão de Manutenções").assertIsDisplayed()
    }
}
