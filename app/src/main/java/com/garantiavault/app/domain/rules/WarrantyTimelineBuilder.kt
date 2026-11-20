package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate

enum class ExpirationHorizon(val labelPt: String) {
    NEXT_30_DAYS("Próximos 30 dias"),
    DAYS_31_TO_90("31 a 90 dias"),
    DAYS_91_TO_180("3 a 6 meses"),
    OVER_180_DAYS("Mais de 6 meses")
}

data class WarrantyTimelineBucket(
    val horizon: ExpirationHorizon,
    val assetCount: Int,
    val totalValueCents: Long,
    val assetNames: List<String>
)

/**
 * Groups currently active warranties into expiration horizons for portfolio risk visibility.
 */
object WarrantyTimelineBuilder {

    fun build(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now()
    ): List<WarrantyTimelineBucket> {
        val grouped = ExpirationHorizon.entries.associateWith { mutableListOf<Asset>() }

        for (asset in assets) {
            val summary = WarrantyCalculator.evaluate(asset, today)
            val days = summary.daysRemaining ?: continue
            if (summary.status != WarrantyStatus.ACTIVE && summary.status != WarrantyStatus.EXPIRING_SOON) {
                continue
            }
            val horizon = when {
                days <= 30L -> ExpirationHorizon.NEXT_30_DAYS
                days <= 90L -> ExpirationHorizon.DAYS_31_TO_90
                days <= 180L -> ExpirationHorizon.DAYS_91_TO_180
                else -> ExpirationHorizon.OVER_180_DAYS
            }
            grouped[horizon]?.add(asset)
        }

        return ExpirationHorizon.entries.map { horizon ->
            val items = grouped[horizon].orEmpty()
            WarrantyTimelineBucket(
                horizon = horizon,
                assetCount = items.size,
                totalValueCents = items.sumOf { it.purchasePriceCents },
                assetNames = items.map { it.name }
            )
        }
    }
}
