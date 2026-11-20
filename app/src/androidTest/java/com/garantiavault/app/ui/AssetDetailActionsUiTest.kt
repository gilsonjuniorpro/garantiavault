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
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssetDetailActionsUiTest {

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
    fun opensAssetDetailTogglesPinAndOpensWarrantyClaimSheet() {
        composeRule.onNodeWithText("Meus Bens").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("MacBook Air M3", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText("MacBook Air M3", substring = true).performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Acionar Garantia")
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Toggle pin action on TopAppBar
        composeRule.onNodeWithContentDescription("Fixar bem").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Bem fixado", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Open Acionar Garantia bottom sheet and verify checklist + SAC buttons
        composeRule.onNodeWithText("Acionar Garantia").performClick()
        composeRule.waitUntil(timeoutMillis = 3_000) {
            composeRule.onAllNodesWithText("Copiar texto")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Checklist antes de abrir o chamado").assertIsDisplayed()
        composeRule.onNodeWithText("Copiar texto").assertIsDisplayed()
        composeRule.onNodeWithText("Compartilhar").assertIsDisplayed()
    }
}
