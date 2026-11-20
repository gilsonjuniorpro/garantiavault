package com.garantiavault.app.ui.assets

import com.garantiavault.app.data.local.JsonFileAssetStore
import com.garantiavault.app.data.network.LatencyMode
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.repository.MockAssetRepository
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.WarrantyStatus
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class AssetsListViewModelTest {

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
    fun `combines query, category, and warranty status filters and resets cleanly`() = runTest {
        val repo = MockAssetRepository(
            localStore = JsonFileAssetStore(File(tempFolder.root, "assets.json")),
            networkSimulator = MockNetworkSimulator(LatencyMode.INSTANT)
        )
        val vm = AssetsListViewModel(
            repository = repo,
            dataChanges = MutableSharedFlow()
        )

        assertEquals(8, vm.uiState.value.items.size)

        vm.toggleCategory(AssetCategory.ELECTRONICS)
        assertEquals(3, vm.uiState.value.items.size)
        assertTrue(vm.uiState.value.hasActiveFilters)

        vm.toggleWarrantyStatus(WarrantyStatus.EXPIRING_SOON)
        assertEquals(1, vm.uiState.value.items.size)
        assertEquals("asset-macbook-m3", vm.uiState.value.items.first().asset.id)

        vm.clearFilters()
        assertFalse(vm.uiState.value.hasActiveFilters)
        assertEquals(8, vm.uiState.value.items.size)
    }
}
