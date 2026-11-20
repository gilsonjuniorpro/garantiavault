package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VaultCalendarBuilderTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `merges warranties, insurance renewals, and maintenances sorted chronologically`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val sections = VaultCalendarBuilder.build(assets, today = today)

        val allEvents = sections.flatMap { it.events }
        assertTrue(allEvents.any { it.type == VaultEventType.WARRANTY_EXPIRY })
        assertTrue(allEvents.any { it.type == VaultEventType.INSURANCE_RENEWAL })
        assertTrue(allEvents.any { it.type == VaultEventType.MAINTENANCE_DUE })

        val dates = allEvents.map { it.date }
        assertTrue(dates == dates.sorted())
    }

    @Test
    fun `filters events by specific VaultEventType`() {
        val assets = SeedDataProvider.createInitialAssets(today)
        val insuranceOnly = VaultCalendarBuilder.build(
            assets = assets,
            filterType = VaultEventType.INSURANCE_RENEWAL,
            today = today
        ).flatMap { it.events }

        assertTrue(insuranceOnly.isNotEmpty())
        assertTrue(insuranceOnly.all { it.type == VaultEventType.INSURANCE_RENEWAL })
    }
}
