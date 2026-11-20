package com.garantiavault.app.ui.dashboard

import com.garantiavault.app.data.local.JsonFileAssetStore
import com.garantiavault.app.data.network.LatencyMode
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.repository.MockAssetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads seeded KPIs, category slices, and immediate attention queue`() = runTest {
        val repo = MockAssetRepository(
            localStore = JsonFileAssetStore(File(tempFolder.root, "dash.json")),
            networkSimulator = MockNetworkSimulator(LatencyMode.INSTANT)
        )
        val vm = DashboardViewModel(
            repository = repo,
            dataChanges = MutableSharedFlow(),
            onDataMutated = {}
        )

        val state = vm.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertEquals(8, state.totalAssetsCount)
        assertEquals(15_088_500L, state.totalPatrimonyCents)
        assertTrue(state.categorySlices.isNotEmpty())
        assertTrue(state.immediateAttention.isNotEmpty())
        assertTrue(state.totalMaintenanceSpentCents > 0L)
    }

    @Test
    fun `surfaces retryable error state and recovers cleanly on reload`() = runTest {
        val simulator = MockNetworkSimulator(LatencyMode.INSTANT)
        simulator.setSimulateNextError(true)
        val repo = MockAssetRepository(
            localStore = JsonFileAssetStore(File(tempFolder.root, "dash_err.json")),
            networkSimulator = simulator
        )

        val vm = DashboardViewModel(
            repository = repo,
            dataChanges = MutableSharedFlow(),
            onDataMutated = {}
        )

        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(vm.uiState.value.snackbarEvent?.isRetryableError == true)

        vm.loadDashboard()
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(8, vm.uiState.value.totalAssetsCount)
    }
}
