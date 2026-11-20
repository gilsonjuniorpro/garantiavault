package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DepreciationEstimatorTest {

    private val today = LocalDate.of(2026, 6, 15)

    private fun assetWith(category: AssetCategory, purchaseDate: LocalDate, priceCents: Long) = Asset(
        id = "a1",
        name = "Test Asset",
        brand = "Brand",
        model = "Model",
        category = category,
        purchaseDate = purchaseDate,
        purchasePriceCents = priceCents,
        storeName = "Store",
        manufacturerWarrantyMonths = 12,
        extendedWarrantyMonths = 0,
        createdAtIso = "2026-01-01T00:00:00Z",
        updatedAtIso = "2026-01-01T00:00:00Z"
    )

    @Test
    fun `retains 100 percent value on purchase date`() {
        val asset = assetWith(AssetCategory.ELECTRONICS, today, 500_000L)
        val estimate = DepreciationEstimator.estimate(asset, today)

        assertEquals(500_000L, estimate.estimatedCurrentValueCents)
        assertEquals(0L, estimate.accumulatedDepreciationCents)
        assertEquals(100, estimate.retainedPercent)
    }

    @Test
    fun `enforces 20 percent residual floor on very old assets`() {
        val veryOld = assetWith(AssetCategory.ELECTRONICS, today.minusYears(25), 1_000_000L)
        val estimate = DepreciationEstimator.estimate(veryOld, today)

        assertEquals(200_000L, estimate.estimatedCurrentValueCents)
        assertEquals(20, estimate.retainedPercent)
        assertTrue(estimate.accumulatedDepreciationCents == 800_000L)
    }
}
