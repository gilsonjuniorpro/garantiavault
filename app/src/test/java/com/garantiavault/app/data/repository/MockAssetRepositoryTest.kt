package com.garantiavault.app.data.repository

import com.garantiavault.app.data.local.JsonFileAssetStore
import com.garantiavault.app.data.network.LatencyMode
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.network.SimulatedNetworkException
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.AssetFilters
import com.garantiavault.app.domain.model.AssetSort
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.rules.WarrantyCalculator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class MockAssetRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val fixedToday = LocalDate.of(2026, 6, 15)

    private fun createRepository(
        file: File = File(tempFolder.root, "garantiavault_v1.json"),
        simulator: MockNetworkSimulator = MockNetworkSimulator(initialMode = LatencyMode.INSTANT)
    ): MockAssetRepository {
        return MockAssetRepository(
            localStore = JsonFileAssetStore(file),
            networkSimulator = simulator,
            todayProvider = { fixedToday }
        )
    }

    @Test
    fun `popula 8 bens iniciais com datas dinamicas coerentes ao inicializar pela primeira vez`() = runTest {
        val repo = createRepository()
        val assets = repo.list()

        assertEquals(8, assets.size)

        val macbook = assets.first { it.name.contains("MacBook Air M3") }
        val macWarranty = WarrantyCalculator.evaluate(macbook, fixedToday)
        assertEquals(WarrantyStatus.EXPIRING_SOON, macWarranty.status)
        assertEquals(18L, macWarranty.daysRemaining)
        assertTrue(macbook.attachments.isNotEmpty())

        val tv = assets.first { it.name.contains("Smart TV Samsung") }
        val tvWarranty = WarrantyCalculator.evaluate(tv, fixedToday)
        assertEquals(WarrantyStatus.EXPIRED, tvWarranty.status)
        assertEquals(-40L, tvWarranty.daysRemaining)

        val ac = assets.first { it.name.contains("Ar-Condicionado LG") }
        assertEquals(fixedToday.minusDays(12), ac.maintenancePlans.first().nextDueDate)
        assertEquals(1, ac.maintenanceLogs.size)

        val civic = assets.first { it.name.contains("Honda Civic") }
        assertEquals(WarrantyStatus.NONE, WarrantyCalculator.evaluate(civic, fixedToday).status)
        assertEquals(2, civic.maintenancePlans.size)
        assertEquals(3, civic.maintenanceLogs.size)

        val nespresso = assets.first { it.name.contains("Nespresso") }
        assertEquals(27L, WarrantyCalculator.evaluate(nespresso, fixedToday).daysRemaining)
    }

    @Test
    fun `persiste criacao, atualizacao, exclusao e recarrega do arquivo JSON`() = runTest {
        val jsonFile = File(tempFolder.root, "garantiavault_v1.json")
        val repo1 = createRepository(file = jsonFile)
        assertEquals(8, repo1.list().size)

        val created = repo1.create(
            Asset(
                id = "asset-custom-1",
                name = "Aspirador Robô Roborock S8",
                brand = "Roborock",
                model = "S8 Pro Ultra",
                category = AssetCategory.HOME,
                purchaseDate = fixedToday.minusDays(10),
                purchasePriceCents = 459_900L,
                storeName = "Amazon Brasil",
                manufacturerWarrantyMonths = 12,
                extendedWarrantyMonths = 0,
                createdAtIso = "2026-06-15T10:00:00Z",
                updatedAtIso = "2026-06-15T10:00:00Z"
            )
        )

        // Nova instância lendo o mesmo arquivo JSON deve enxergar o bem salvo
        val repo2 = createRepository(file = jsonFile)
        val fetched = repo2.getById(created.id)
        assertNotNull(fetched)
        assertEquals("Aspirador Robô Roborock S8", fetched?.name)
        assertEquals(9, repo2.list().size)

        repo2.update(fetched!!.copy(storeName = "Mercado Livre"))
        assertEquals("Mercado Livre", repo2.getById(created.id)?.storeName)

        repo2.delete(created.id)
        assertNull(repo2.getById(created.id))
        assertEquals(8, repo2.list().size)
    }

    @Test
    fun `filtra por busca, categoria, status de garantia e ordenacao`() = runTest {
        val repo = createRepository()

        val searchResults = repo.list(AssetFilters(query = "Brastemp"))
        assertEquals(1, searchResults.size)
        assertEquals("Geladeira Brastemp Frost Free 400L", searchResults.first().name)

        val expiring = repo.list(AssetFilters(warrantyStatus = WarrantyStatus.EXPIRING_SOON))
        assertEquals(2, expiring.size)

        val appliances = repo.list(AssetFilters(category = AssetCategory.APPLIANCES))
        assertEquals(3, appliances.size)

        val byPriceDesc = repo.list(AssetFilters(sortBy = AssetSort.PRICE_DESC))
        assertEquals("Honda Civic EXL 2021", byPriceDesc.first().name)

        val byNameAsc = repo.list(AssetFilters(sortBy = AssetSort.NAME_ASC))
        assertTrue(byNameAsc.first().name.startsWith("Ar-Condicionado"))
    }

    @Test
    fun `logMaintenance atualiza historico e recalcula proxima data do plano`() = runTest {
        val repo = createRepository()
        val ac = repo.list().first { it.id == "asset-lg-ac" }
        val plan = ac.maintenancePlans.first()

        val updated = repo.logMaintenance(
            assetId = ac.id,
            log = MaintenanceLog(
                id = "log-new",
                planId = plan.id,
                title = plan.title,
                performedAt = fixedToday,
                costCents = 24_000L,
                providerName = "Frio Sul"
            )
        )

        assertEquals(2, updated.maintenanceLogs.size)
        assertEquals(fixedToday, updated.maintenancePlans.first().lastPerformedAt)
        assertEquals(fixedToday.plusMonths(6), updated.maintenancePlans.first().nextDueDate)
    }

    @Test
    fun `simulador de rede falha uma vez quando erro esta ativado e permite retry com sucesso`() = runTest {
        val simulator = MockNetworkSimulator(initialMode = LatencyMode.INSTANT)
        val repo = createRepository(simulator = simulator)

        simulator.setSimulateNextError(true)
        var failed = false
        try {
            repo.list()
        } catch (e: SimulatedNetworkException) {
            failed = true
        }
        assertTrue(failed)

        // Na tentativa seguinte (retry), o erro one-shot já foi consumido e a requisição funciona
        val recovered = repo.list()
        assertEquals(8, recovered.size)
    }

    @Test
    fun `resetDemoData restaura os 8 itens originais apos exclusoes`() = runTest {
        val repo = createRepository()
        repo.delete("asset-macbook-m3")
        assertEquals(7, repo.list().size)

        repo.resetDemoData()
        val restored = repo.list()
        assertEquals(8, restored.size)
        assertNotNull(restored.firstOrNull { it.id == "asset-macbook-m3" })
    }

    @Test
    fun `togglePinned anchors asset at the top regardless of sort order`() = runTest {
        val repo = createRepository()
        val toggled = repo.togglePinned("asset-nespresso-pop")
        assertTrue(toggled.isPinned)

        val sortedByPrice = repo.list(AssetFilters(sortBy = AssetSort.PRICE_DESC))
        assertEquals("asset-nespresso-pop", sortedByPrice.first().id)

        val unpinned = repo.togglePinned("asset-nespresso-pop")
        assertEquals(false, unpinned.isPinned)
        val afterUnpin = repo.list(AssetFilters(sortBy = AssetSort.PRICE_DESC))
        assertEquals("asset-honda-civic", afterUnpin.first().id)
    }
}
