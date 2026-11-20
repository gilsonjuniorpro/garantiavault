package com.garantiavault.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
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
class AssetsSearchAndFilterUiTest {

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
    fun filtersAssetsBySearchQueryAndWarrantyStatusAndClearsFilters() {
        composeRule.onNodeWithText("Meus Bens").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("MacBook Air M3", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }

        // Filter by Expirada chip
        composeRule.onNodeWithText("Expirada").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Smart TV Samsung", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Smart TV Samsung", substring = true).assertIsDisplayed()

        // Clear filters and verify search by room location
        composeRule.onNodeWithText("Limpar filtros").performClick()
        composeRule.onNodeWithText("Buscar por nome", substring = true).performTextInput("Garagem")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Honda Civic EXL 2021", substring = true)
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Honda Civic EXL 2021", substring = true).assertIsDisplayed()
    }
}
