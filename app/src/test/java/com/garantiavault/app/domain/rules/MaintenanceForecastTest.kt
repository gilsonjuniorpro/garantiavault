package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class MaintenanceForecastTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `projects requested number of consecutive months starting from current month`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val points = MaintenanceForecast.project(assets, today, monthsAhead = 12)

        assertEquals(12, points.size)
        assertEquals(YearMonth.of(2026, 6), points.first().yearMonth)
        assertEquals(YearMonth.of(2027, 5), points.last().yearMonth)
        // Current month includes overdue AC cleaning + Purifier filter + Civic oil
        assertTrue(points.first().scheduledCount >= 3)
        assertTrue(points.first().estimatedCostCents >= 85_900L)
    }
}
