package com.garantiavault.app.domain.rules

import com.garantiavault.app.data.seed.SeedDataProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WarrantyClaimBuilderTest {

    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `builds practical checklist and complete SAC message with NF-e and serial details`() {
        val macbook = SeedDataProvider.createInitialAssets(today).first { it.id == "asset-macbook-m3" }
        val claim = WarrantyClaimBuilder.build(macbook, today)

        assertEquals(5, claim.checklist.size)
        assertTrue(claim.sacMessage.contains("MacBook Air M3"))
        assertTrue(claim.sacMessage.contains("C02M3X9Q6L42"))
        assertTrue(claim.sacMessage.contains("R$ 8.499,00"))
        assertTrue(claim.sacMessage.contains("Apple Store Brasil"))
        assertTrue(claim.sacMessage.contains("12 meses de fabricante"))
    }

    @Test
    fun `mentions extended warranty months in SAC message when present`() {
        val fridge = SeedDataProvider.createInitialAssets(today).first { it.id == "asset-brastemp-fridge" }
        val claim = WarrantyClaimBuilder.build(fridge, today)

        assertTrue(claim.sacMessage.contains("+ 24 meses de garantia estendida"))
    }
}
