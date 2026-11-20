package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PatrimonyAnalyticsTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `returns zeroed snapshot when asset list is empty`() {
        val snapshot = PatrimonyAnalytics.analyze(emptyList(), today)
        assertEquals(0L, snapshot.totalAcquisitionCents)
        assertEquals(0L, snapshot.totalCostOfOwnershipCents)
        assertEquals(0, snapshot.coverageRatioPercent)
        assertTrue(snapshot.topMaintenanceAssets.isEmpty())
    }

    @Test
    fun `calculates TCO, maintenance totals, and coverage ratio for seeded vault`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val snapshot = PatrimonyAnalytics.analyze(assets, today)

        assertEquals(15_088_500L, snapshot.totalAcquisitionCents)
        assertEquals(222_500L, snapshot.totalMaintenanceSpentCents)
        assertEquals(15_311_000L, snapshot.totalCostOfOwnershipCents)
        assertEquals(15_088_500L / 8L, snapshot.averageAssetValueCents)
        assertTrue(snapshot.coverageRatioPercent in 1..99)
        assertEquals("Honda Civic EXL 2021", snapshot.topMaintenanceAssets.first().assetName)
    }
}
