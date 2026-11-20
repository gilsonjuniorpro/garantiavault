package com.garantiavault.app.data.repository

import com.garantiavault.app.data.local.AssetLocalStore
import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.seed.SeedDataProvider
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetFilters
import com.garantiavault.app.domain.model.AssetSort
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.repository.AssetRepository
import com.garantiavault.app.domain.rules.MaintenanceRules
import com.garantiavault.app.domain.rules.WarrantyCalculator
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.LocalDate

/**
 * Implementação local da Fase 1 do [AssetRepository].
 * Mantém persistência em JSON no dispositivo e passa todas as operações pelo [MockNetworkSimulator].
 */
class MockAssetRepository(
    private val localStore: AssetLocalStore,
    private val networkSimulator: MockNetworkSimulator,
    private val attachmentStorage: AttachmentStorage? = null,
    private val todayProvider: () -> LocalDate = { LocalDate.now() }
) : AssetRepository {

    private val mutex = Mutex()
    private var cache: MutableList<Asset>? = null

    override suspend fun list(filters: AssetFilters): List<Asset> {
        return networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                applyFiltersAndSort(assets, filters, todayProvider())
            }
        }
    }

    override suspend fun getById(id: String): Asset? {
        return networkSimulator.execute {
            mutex.withLock {
                ensureLoadedLocked().firstOrNull { it.id == id }
            }
        }
    }

    override suspend fun create(asset: Asset): Asset {
        return networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                val nowIso = Instant.now().toString()
                val prepared = asset.copy(
                    createdAtIso = asset.createdAtIso.ifBlank { nowIso },
                    updatedAtIso = nowIso
                )
                assets.add(0, prepared)
                localStore.writeAll(assets)
                prepared
            }
        }
    }

    override suspend fun update(asset: Asset): Asset {
        return networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                val index = assets.indexOfFirst { it.id == asset.id }
                require(index >= 0) { "Bem não encontrado para atualização: ${asset.id}" }
                val updated = asset.copy(updatedAtIso = Instant.now().toString())
                assets[index] = updated
                localStore.writeAll(assets)
                updated
            }
        }
    }

    override suspend fun delete(id: String) {
        networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                assets.removeAll { it.id == id }
                localStore.writeAll(assets)
            }
        }
    }

    override suspend fun logMaintenance(assetId: String, log: MaintenanceLog): Asset {
        return networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                val index = assets.indexOfFirst { it.id == assetId }
                require(index >= 0) { "Bem não encontrado para registro de manutenção: $assetId" }
                val updated = MaintenanceRules.applyMaintenanceLog(assets[index], log)
                assets[index] = updated
                localStore.writeAll(assets)
                updated
            }
        }
    }

    override suspend fun togglePinned(assetId: String): Asset {
        return networkSimulator.execute {
            mutex.withLock {
                val assets = ensureLoadedLocked()
                val index = assets.indexOfFirst { it.id == assetId }
                require(index >= 0) { "Bem não encontrado para fixar: $assetId" }
                val current = assets[index]
                val updated = current.copy(
                    isPinned = !current.isPinned,
                    updatedAtIso = Instant.now().toString()
                )
                assets[index] = updated
                localStore.writeAll(assets)
                updated
            }
        }
    }

    override suspend fun replaceAll(assets: List<Asset>) {
        networkSimulator.execute {
            mutex.withLock {
                val copy = assets.toMutableList()
                cache = copy
                localStore.writeAll(copy)
            }
        }
    }

    override suspend fun resetDemoData() {
        networkSimulator.execute {
            mutex.withLock {
                val seeded = SeedDataProvider.createInitialAssets(
                    today = todayProvider(),
                    attachmentStorage = attachmentStorage
                ).toMutableList()
                cache = seeded
                localStore.writeAll(seeded)
            }
        }
    }

    private fun ensureLoadedLocked(): MutableList<Asset> {
        cache?.let { return it }
        val persisted = localStore.readAll()
        val loaded = if (persisted != null) {
            persisted.toMutableList()
        } else {
            val seeded = SeedDataProvider.createInitialAssets(
                today = todayProvider(),
                attachmentStorage = attachmentStorage
            )
            localStore.writeAll(seeded)
            seeded.toMutableList()
        }
        cache = loaded
        return loaded
    }

    private fun applyFiltersAndSort(
        assets: List<Asset>,
        filters: AssetFilters,
        today: LocalDate
    ): List<Asset> {
        val normalizedQuery = filters.query.trim().lowercase()

        val filtered = assets.filter { asset ->
            val matchesQuery = normalizedQuery.isEmpty() ||
                asset.name.lowercase().contains(normalizedQuery) ||
                asset.brand.lowercase().contains(normalizedQuery) ||
                asset.model.lowercase().contains(normalizedQuery) ||
                asset.storeName.lowercase().contains(normalizedQuery) ||
                (asset.serialNumber?.lowercase()?.contains(normalizedQuery) == true) ||
                (asset.roomLocation?.lowercase()?.contains(normalizedQuery) == true) ||
                asset.tags.any { it.lowercase().contains(normalizedQuery) } ||
                (asset.insurancePolicy?.insurerName?.lowercase()?.contains(normalizedQuery) == true)

            val matchesCategory = filters.category == null || asset.category == filters.category

            val matchesStatus = filters.warrantyStatus == null ||
                WarrantyCalculator.evaluate(asset, today).status == filters.warrantyStatus

            matchesQuery && matchesCategory && matchesStatus
        }

        val baseComparator = when (filters.sortBy) {
            AssetSort.EXPIRY_ASC -> compareBy<Asset> { asset ->
                val summary = WarrantyCalculator.evaluate(asset, today)
                // Prioriza garantias com prazo mais próximo (vencendo -> ativas -> expiradas -> sem garantia)
                when {
                    summary.daysRemaining == null -> Long.MAX_VALUE
                    summary.daysRemaining < 0L -> 1_000_000L - summary.daysRemaining
                    else -> summary.daysRemaining
                }
            }.thenBy { it.name.lowercase() }
            AssetSort.PRICE_DESC -> compareByDescending<Asset> { it.purchasePriceCents }
            AssetSort.RECENT -> compareByDescending<Asset> { it.purchaseDate }
            AssetSort.NAME_ASC -> compareBy<Asset> { it.name.lowercase() }
        }

        return filtered.sortedWith(
            compareByDescending<Asset> { it.isPinned }.then(baseComparator)
        )
    }
}
