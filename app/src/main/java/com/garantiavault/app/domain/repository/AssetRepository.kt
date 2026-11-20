package com.garantiavault.app.domain.repository

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetFilters
import com.garantiavault.app.domain.model.MaintenanceLog

/**
 * Contrato principal de persistência e consulta de bens.
 * Na Fase 2, basta substituir a implementação local por Room + API remota mantendo este contrato.
 */
interface AssetRepository {
    suspend fun list(filters: AssetFilters = AssetFilters()): List<Asset>
    suspend fun getById(id: String): Asset?
    suspend fun create(asset: Asset): Asset
    suspend fun update(asset: Asset): Asset
    suspend fun delete(id: String)
    suspend fun logMaintenance(assetId: String, log: MaintenanceLog): Asset
    suspend fun togglePinned(assetId: String): Asset
    suspend fun replaceAll(assets: List<Asset>)
    suspend fun resetDemoData()
}
