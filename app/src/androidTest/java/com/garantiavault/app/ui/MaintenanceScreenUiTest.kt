package com.garantiavault.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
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
class MaintenanceScreenUiTest {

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
    fun filtersMaintenanceSectionsAndOpensQuickCompleteSheet() {
        composeRule.onNodeWithText("Manutenções").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Higienização e limpeza de filtros")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Filter to overdue chip only (first "Atrasadas" is the FilterChip)
        composeRule.onAllNodesWithText("Atrasadas").onFirst().performClick()
        composeRule.onNodeWithText("Higienização e limpeza de filtros").assertIsDisplayed()

        // Tap Concluir quick button to open bottom sheet
        composeRule.onAllNodesWithText("Concluir").onFirst().performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Concluir Manutenção")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Concluir Manutenção").assertIsDisplayed()
        composeRule.onNodeWithText("Salvar registro").assertIsDisplayed()
    }
}
