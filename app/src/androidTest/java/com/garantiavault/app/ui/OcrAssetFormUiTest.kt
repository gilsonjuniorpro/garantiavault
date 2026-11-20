package com.garantiavault.app.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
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
class OcrAssetFormUiTest {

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
    fun extractsNotebookPresetViaOcrAndSavesAssetToVault() {
        composeRule.onNodeWithContentDescription("Adicionar bem").performClick()
        composeRule.onNodeWithText("Novo Bem").assertIsDisplayed()

        // Tap Notebook 1-tap demo OCR preset
        composeRule.onNodeWithText("Notebook").performClick()

        // Wait for 1.5s OCR extraction to populate fields and display confidence badge
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.onAllNodesWithText("97% confiança", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("97% confiança", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Notebook Dell XPS 13", substring = true).assertIsDisplayed()

        // Scroll to save button and invoke save action (bypasses transient OCR Snackbar overlay)
        composeRule.onNodeWithText("Salvar Bem no Cofre")
            .performScrollTo()
            .performSemanticsAction(SemanticsActions.OnClick)

        // Lands on Asset Detail screen for the newly saved asset
        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.onAllNodesWithText("Acionar Garantia")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Acionar Garantia").assertIsDisplayed()
    }
}
