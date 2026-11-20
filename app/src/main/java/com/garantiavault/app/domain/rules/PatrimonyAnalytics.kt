package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate

data class AssetTcoEntry(
    val assetId: String,
    val assetName: String,
    val purchasePriceCents: Long,
    val maintenanceSpentCents: Long,
    val totalOwnershipCents: Long
)

data class PatrimonySnapshot(
    val totalAcquisitionCents: Long,
    val totalMaintenanceSpentCents: Long,
    val totalCostOfOwnershipCents: Long,
    val coveredPatrimonyCents: Long,
    val coverageRatioPercent: Int,
    val averageAssetValueCents: Long,
    val topMaintenanceAssets: List<AssetTcoEntry>
)

/**
 * Pure domain analytics engine calculating portfolio TCO, warranty coverage ratio,
 * average asset value, and highest-maintenance items using exact integer cents.
 */
object PatrimonyAnalytics {

    fun analyze(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now(),
        topLimit: Int = 5
    ): PatrimonySnapshot {
        if (assets.isEmpty()) {
            return PatrimonySnapshot(
                totalAcquisitionCents = 0L,
                totalMaintenanceSpentCents = 0L,
                totalCostOfOwnershipCents = 0L,
                coveredPatrimonyCents = 0L,
                coverageRatioPercent = 0,
                averageAssetValueCents = 0L,
                topMaintenanceAssets = emptyList()
            )
        }

        val totalAcquisition = assets.sumOf { it.purchasePriceCents }
        val totalMaintenance = assets.sumOf { asset ->
            asset.maintenanceLogs.sumOf { it.costCents }
        }
        val coveredPatrimony = assets
            .filter { asset ->
                val status = WarrantyCalculator.evaluate(asset, today).status
                status == WarrantyStatus.ACTIVE || status == WarrantyStatus.EXPIRING_SOON
            }
            .sumOf { it.purchasePriceCents }

        val coverageRatio = if (totalAcquisition > 0L) {
            ((coveredPatrimony * 100.0) / totalAcquisition.toDouble()).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val averageValue = totalAcquisition / assets.size.toLong()

        val topMaintenance = assets
            .map { asset ->
                val spent = asset.maintenanceLogs.sumOf { it.costCents }
                AssetTcoEntry(
                    assetId = asset.id,
                    assetName = asset.name,
                    purchasePriceCents = asset.purchasePriceCents,
                    maintenanceSpentCents = spent,
                    totalOwnershipCents = asset.purchasePriceCents + spent
                )
            }
            .filter { it.maintenanceSpentCents > 0L }
            .sortedByDescending { it.maintenanceSpentCents }
            .take(topLimit)

        return PatrimonySnapshot(
            totalAcquisitionCents = totalAcquisition,
            totalMaintenanceSpentCents = totalMaintenance,
            totalCostOfOwnershipCents = totalAcquisition + totalMaintenance,
            coveredPatrimonyCents = coveredPatrimony,
            coverageRatioPercent = coverageRatio,
            averageAssetValueCents = averageValue,
            topMaintenanceAssets = topMaintenance
        )
    }
}
