package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset

data class StoreSpendEntry(
    val storeName: String,
    val assetCount: Int,
    val totalSpentCents: Long,
    val averageWarrantyMonths: Int
)

/**
 * Aggregates household spend, asset volume, and average warranty duration by retailer/store.
 */
object StoreSpendAnalytics {

    fun rankStores(assets: List<Asset>, limit: Int = 5): List<StoreSpendEntry> {
        if (assets.isEmpty()) return emptyList()

        return assets
            .groupBy { it.storeName.trim().ifBlank { "Sem loja informada" } }
            .map { (store, group) ->
                val avgMonths = group
                    .map { it.manufacturerWarrantyMonths + it.extendedWarrantyMonths }
                    .average()
                    .toInt()
                StoreSpendEntry(
                    storeName = store,
                    assetCount = group.size,
                    totalSpentCents = group.sumOf { it.purchasePriceCents },
                    averageWarrantyMonths = avgMonths
                )
            }
            .sortedByDescending { it.totalSpentCents }
            .take(limit)
    }
}
