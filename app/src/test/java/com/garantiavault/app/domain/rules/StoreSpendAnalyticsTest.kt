package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StoreSpendAnalyticsTest {

    @Test
    fun `returns empty ranking for empty vault`() {
        assertTrue(StoreSpendAnalytics.rankStores(emptyList()).isEmpty())
    }

    @Test
    fun `ranks seeded stores descending by total acquisition spend`() {
        val assets = SeedDataProvider.createInitialAssets(LocalDate.of(2026, 6, 15))
        val topStores = StoreSpendAnalytics.rankStores(assets, limit = 5)

        assertEquals(5, topStores.size)
        assertEquals("Honda Daitan Jardins", topStores.first().storeName)
        assertEquals(12_800_000L, topStores.first().totalSpentCents)
        assertEquals("Apple Store Brasil", topStores[1].storeName)
        assertTrue(topStores[0].totalSpentCents >= topStores[1].totalSpentCents)
    }
}
