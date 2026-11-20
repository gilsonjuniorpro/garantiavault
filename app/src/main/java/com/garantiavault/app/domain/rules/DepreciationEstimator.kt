package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.pow
import kotlin.math.roundToLong

data class DepreciationEstimate(
    val estimatedCurrentValueCents: Long,
    val accumulatedDepreciationCents: Long,
    val retainedPercent: Int,
    val annualRatePercent: Int
)

/**
 * Estimates current resale value using category-specific declining-balance annual
 * depreciation rates with a residual floor of 20% of acquisition value.
 */
object DepreciationEstimator {

    private const val RESIDUAL_FLOOR_RATIO = 0.20

    fun estimate(asset: Asset, today: LocalDate = LocalDate.now()): DepreciationEstimate {
        val annualRate = annualDepreciationRate(asset.category)
        val annualRatePercent = (annualRate * 100.0).toInt()
        val elapsedDays = ChronoUnit.DAYS.between(asset.purchaseDate, today).coerceAtLeast(0L)
        val yearsElapsed = elapsedDays.toDouble() / 365.25

        val retentionRatio = (1.0 - annualRate).pow(yearsElapsed)
            .coerceIn(RESIDUAL_FLOOR_RATIO, 1.0)

        val estimatedValue = (asset.purchasePriceCents.toDouble() * retentionRatio).roundToLong()
        val depreciation = (asset.purchasePriceCents - estimatedValue).coerceAtLeast(0L)
        val retainedPct = (retentionRatio * 100.0).toInt().coerceIn(0, 100)

        return DepreciationEstimate(
            estimatedCurrentValueCents = estimatedValue,
            accumulatedDepreciationCents = depreciation,
            retainedPercent = retainedPct,
            annualRatePercent = annualRatePercent
        )
    }

    private fun annualDepreciationRate(category: AssetCategory): Double = when (category) {
        AssetCategory.ELECTRONICS -> 0.22
        AssetCategory.APPLIANCES -> 0.12
        AssetCategory.VEHICLE -> 0.10
        AssetCategory.HOME -> 0.10
        AssetCategory.TOOLS -> 0.08
        AssetCategory.OTHER -> 0.15
    }
}
