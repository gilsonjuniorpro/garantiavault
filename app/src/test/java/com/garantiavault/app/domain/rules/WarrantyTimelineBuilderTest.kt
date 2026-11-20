package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class WarrantyTimelineBuilderTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `buckets active warranties across four time horizons`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val buckets = WarrantyTimelineBuilder.build(assets, today)

        assertEquals(4, buckets.size)
        val next30 = buckets.first { it.horizon == ExpirationHorizon.NEXT_30_DAYS }
        // MacBook Air M3 (18d) + Nespresso (27d)
        assertEquals(2, next30.assetCount)

        val totalActiveBucketed = buckets.sumOf { it.assetCount }
        // 8 seeded assets minus Honda Civic (NONE) and Samsung TV (EXPIRED) = 6 active/expiring
        assertEquals(6, totalActiveBucketed)
    }
}
