package com.garantiavault.app.ui.maintenance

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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModelTest {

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
    fun `filters maintenance items by urgency tab and search query`() = runTest {
        val repo = MockAssetRepository(
            localStore = JsonFileAssetStore(File(tempFolder.root, "maint.json")),
            networkSimulator = MockNetworkSimulator(LatencyMode.INSTANT)
        )
        val vm = MaintenanceViewModel(
            repository = repo,
            dataChanges = MutableSharedFlow(),
            onDataMutated = {}
        )

        assertTrue(vm.uiState.value.overdue.isNotEmpty())
        assertTrue(vm.uiState.value.completedHistory.isNotEmpty())

        vm.selectFilter(MaintenanceFilter.OVERDUE)
        assertTrue(vm.uiState.value.overdue.isNotEmpty())
        assertTrue(vm.uiState.value.dueSoon.isEmpty())
        assertTrue(vm.uiState.value.upcoming.isEmpty())
        assertTrue(vm.uiState.value.completedHistory.isEmpty())

        vm.selectFilter(MaintenanceFilter.ALL)
        vm.updateSearchQuery("Honda Civic")
        assertTrue(vm.uiState.value.overdue.isEmpty())
        assertEquals(1, vm.uiState.value.dueSoon.size)
        assertEquals(3, vm.uiState.value.completedHistory.size)
    }
}
