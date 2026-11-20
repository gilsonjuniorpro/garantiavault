package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.WarrantyStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WarrantyCalculatorTest {

    private val referenceToday = LocalDate.of(2026, 6, 15)

    @Test
    fun `retorna NONE quando garantia fabricante e estendida somam zero`() {
        val summary = WarrantyCalculator.evaluate(
            purchaseDate = LocalDate.of(2024, 1, 10),
            manufacturerWarrantyMonths = 0,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )

        assertEquals(WarrantyStatus.NONE, summary.status)
        assertEquals(0, summary.totalMonths)
        assertNull(summary.endDate)
        assertNull(summary.daysRemaining)
        assertEquals(0f, summary.consumedFraction, 0.0001f)
        assertEquals("Sem garantia cadastrada", summary.countdownLabel)
    }

    @Test
    fun `soma garantia fabricante e estendida corretamente e classifica ACTIVE`() {
        val purchase = LocalDate.of(2025, 11, 15)
        val summary = WarrantyCalculator.evaluate(
            purchaseDate = purchase,
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 24,
            today = referenceToday
        )

        assertEquals(WarrantyStatus.ACTIVE, summary.status)
        assertEquals(36, summary.totalMonths)
        assertEquals(LocalDate.of(2028, 11, 15), summary.endDate)
        assertTrue(summary.consumedFraction in 0.1f..0.3f)
    }

    @Test
    fun `classifica EXPIRING_SOON quando faltam exatamente 30 dias e 18 dias e 0 dias`() {
        val endIn30 = referenceToday.plusDays(30)
        val summary30 = WarrantyCalculator.evaluate(
            purchaseDate = endIn30.minusMonths(12),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )
        assertEquals(WarrantyStatus.EXPIRING_SOON, summary30.status)
        assertEquals(30L, summary30.daysRemaining)
        assertEquals("Faltam 30 dias", summary30.countdownLabel)

        val endIn18 = referenceToday.plusDays(18)
        val summary18 = WarrantyCalculator.evaluate(
            purchaseDate = endIn18.minusMonths(12),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )
        assertEquals(WarrantyStatus.EXPIRING_SOON, summary18.status)
        assertEquals(18L, summary18.daysRemaining)
        assertEquals("Faltam 18 dias", summary18.countdownLabel)

        val endsToday = WarrantyCalculator.evaluate(
            purchaseDate = referenceToday.minusMonths(12),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )
        assertEquals(WarrantyStatus.EXPIRING_SOON, endsToday.status)
        assertEquals(0L, endsToday.daysRemaining)
        assertEquals("Vence hoje", endsToday.countdownLabel)
    }

    @Test
    fun `classifica ACTIVE quando faltam 31 dias`() {
        val endIn31 = referenceToday.plusDays(31)
        val summary = WarrantyCalculator.evaluate(
            purchaseDate = endIn31.minusMonths(12),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )
        assertEquals(WarrantyStatus.ACTIVE, summary.status)
        assertEquals(31L, summary.daysRemaining)
    }

    @Test
    fun `classifica EXPIRED e limita percentual consumido em 1 quando garantia ja venceu`() {
        val end40DaysAgo = referenceToday.minusDays(40)
        val summary = WarrantyCalculator.evaluate(
            purchaseDate = end40DaysAgo.minusMonths(12),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )

        assertEquals(WarrantyStatus.EXPIRED, summary.status)
        assertEquals(-40L, summary.daysRemaining)
        assertEquals(1f, summary.consumedFraction, 0.0001f)
        assertEquals("Expirada há 40 dias", summary.countdownLabel)
    }

    @Test
    fun `limita percentual consumido em 0 quando data da compra e futura`() {
        val summary = WarrantyCalculator.evaluate(
            purchaseDate = referenceToday.plusDays(5),
            manufacturerWarrantyMonths = 12,
            extendedWarrantyMonths = 0,
            today = referenceToday
        )

        assertEquals(WarrantyStatus.ACTIVE, summary.status)
        assertEquals(0f, summary.consumedFraction, 0.0001f)
    }
}
