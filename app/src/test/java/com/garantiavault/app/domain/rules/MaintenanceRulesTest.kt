package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AssetCategory
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MaintenanceRulesTest {

    private val today = LocalDate.of(2026, 6, 15)

    private fun sampleAsset(): Asset = Asset(
        id = "asset-1",
        name = "Ar-Condicionado LG",
        brand = "LG",
        model = "Dual Inverter 12000",
        category = AssetCategory.APPLIANCES,
        purchaseDate = LocalDate.of(2025, 10, 1),
        purchasePriceCents = 289_000L,
        storeName = "Fast Shop",
        manufacturerWarrantyMonths = 12,
        extendedWarrantyMonths = 0,
        maintenancePlans = listOf(
            MaintenancePlan(
                id = "plan-1",
                assetId = "asset-1",
                title = "Higienização e limpeza de filtros",
                intervalMonths = 6,
                lastPerformedAt = LocalDate.of(2025, 12, 3),
                nextDueDate = LocalDate.of(2026, 6, 3),
                estimatedCostCents = 22_000L
            )
        ),
        maintenanceLogs = emptyList(),
        createdAtIso = "2025-10-01T10:00:00Z",
        updatedAtIso = "2025-10-01T10:00:00Z"
    )

    @Test
    fun `recalcula lastPerformedAt e nextDueDate ao registrar manutencao vinculada a um plano`() {
        val asset = sampleAsset()
        val performedDate = LocalDate.of(2026, 6, 15)
        val log = MaintenanceLog(
            id = "log-1",
            planId = "plan-1",
            title = "Higienização e limpeza de filtros",
            performedAt = performedDate,
            costCents = 21_500L,
            providerName = "ClimaTech",
            notes = "Limpeza completa"
        )

        val updated = MaintenanceRules.applyMaintenanceLog(asset, log)

        assertEquals(1, updated.maintenanceLogs.size)
        assertEquals(log, updated.maintenanceLogs.first())

        val updatedPlan = updated.maintenancePlans.first()
        assertEquals(performedDate, updatedPlan.lastPerformedAt)
        assertEquals(LocalDate.of(2026, 12, 15), updatedPlan.nextDueDate)
    }

    @Test
    fun `nao altera planos recorrentes quando o log e de manutencao avulsa`() {
        val asset = sampleAsset()
        val originalDueDate = asset.maintenancePlans.first().nextDueDate
        val adHocLog = MaintenanceLog(
            id = "log-adhoc",
            planId = null,
            title = "Troca do controle remoto",
            performedAt = today,
            costCents = 8_500L
        )

        val updated = MaintenanceRules.applyMaintenanceLog(asset, adHocLog)

        assertEquals(1, updated.maintenanceLogs.size)
        assertEquals(originalDueDate, updated.maintenancePlans.first().nextDueDate)
    }

    @Test
    fun `classifica urgencia corretamente entre atrasada, proximos 30 dias e futura`() {
        assertEquals(MaintenanceUrgency.OVERDUE, MaintenanceRules.classifyUrgency(today.minusDays(1), today))
        assertEquals(MaintenanceUrgency.DUE_SOON, MaintenanceRules.classifyUrgency(today, today))
        assertEquals(MaintenanceUrgency.DUE_SOON, MaintenanceRules.classifyUrgency(today.plusDays(30), today))
        assertEquals(MaintenanceUrgency.UPCOMING, MaintenanceRules.classifyUrgency(today.plusDays(31), today))
    }

    @Test
    fun `prioriza manutencoes atrasadas antes de garantias vencendo na lista de atencao imediata`() {
        val overdueMaintenanceAsset = sampleAsset() // vencida há 12 dias
        val expiringWarrantyAsset = sampleAsset().copy(
            id = "asset-2",
            name = "MacBook Air M3",
            purchaseDate = today.plusDays(18).minusMonths(12),
            manufacturerWarrantyMonths = 12,
            maintenancePlans = emptyList()
        )

        val attention = MaintenanceRules.buildImmediateAttentionList(
            assets = listOf(expiringWarrantyAsset, overdueMaintenanceAsset),
            today = today
        )

        assertEquals(2, attention.size)
        assertTrue(attention.first() is AttentionItem.PendingMaintenance)
        assertTrue(attention[1] is AttentionItem.ExpiringWarranty)
    }
}
