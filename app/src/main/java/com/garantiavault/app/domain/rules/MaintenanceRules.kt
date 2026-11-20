package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.MaintenanceLog
import com.garantiavault.app.domain.model.MaintenancePlan
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class MaintenanceUrgency {
    OVERDUE,
    DUE_SOON,
    UPCOMING
}

data class ScheduledMaintenanceItem(
    val assetId: String,
    val assetName: String,
    val assetBrandModel: String,
    val plan: MaintenancePlan,
    val urgency: MaintenanceUrgency,
    val daysDelta: Long,
    val dueLabel: String
)

data class CompletedMaintenanceItem(
    val assetId: String,
    val assetName: String,
    val log: MaintenanceLog
)

sealed interface AttentionItem {
    val assetId: String
    val assetName: String
    val title: String
    val subtitle: String
    val urgencyScore: Long
    val isCritical: Boolean

    data class ExpiringWarranty(
        override val assetId: String,
        override val assetName: String,
        override val title: String,
        override val subtitle: String,
        val daysRemaining: Long,
        override val urgencyScore: Long,
        override val isCritical: Boolean
    ) : AttentionItem

    data class PendingMaintenance(
        override val assetId: String,
        override val assetName: String,
        override val title: String,
        override val subtitle: String,
        val plan: MaintenancePlan,
        val daysDelta: Long,
        override val urgencyScore: Long,
        override val isCritical: Boolean
    ) : AttentionItem
}

object MaintenanceRules {

    private const val DUE_SOON_WINDOW_DAYS = 30L

    /**
     * Aplica o registro de manutenção concluída e, quando vinculada a um plano recorrente,
     * atualiza a última execução e projeta a próxima data prevista a partir de [log.performedAt].
     */
    fun applyMaintenanceLog(
        asset: Asset,
        log: MaintenanceLog,
        updatedAtIso: String = Instant.now().toString()
    ): Asset {
        val updatedPlans = asset.maintenancePlans.map { plan ->
            if (log.planId != null && plan.id == log.planId) {
                plan.copy(
                    lastPerformedAt = log.performedAt,
                    nextDueDate = log.performedAt.plusMonths(plan.intervalMonths.coerceAtLeast(1).toLong())
                )
            } else {
                plan
            }
        }
        val updatedLogs = (asset.maintenanceLogs + log)
            .sortedByDescending { it.performedAt }

        return asset.copy(
            maintenancePlans = updatedPlans,
            maintenanceLogs = updatedLogs,
            updatedAtIso = updatedAtIso
        )
    }

    fun classifyUrgency(nextDueDate: LocalDate, today: LocalDate = LocalDate.now()): MaintenanceUrgency {
        val daysDelta = ChronoUnit.DAYS.between(today, nextDueDate)
        return when {
            daysDelta < 0L -> MaintenanceUrgency.OVERDUE
            daysDelta <= DUE_SOON_WINDOW_DAYS -> MaintenanceUrgency.DUE_SOON
            else -> MaintenanceUrgency.UPCOMING
        }
    }

    fun formatDueLabel(nextDueDate: LocalDate, today: LocalDate = LocalDate.now()): String {
        val daysDelta = ChronoUnit.DAYS.between(today, nextDueDate)
        return when {
            daysDelta < 0L -> {
                val overdue = abs(daysDelta)
                if (overdue == 1L) "Atrasada há 1 dia" else "Atrasada há $overdue dias"
            }
            daysDelta == 0L -> "Vence hoje"
            daysDelta == 1L -> "Vence amanhã"
            else -> "Vence em $daysDelta dias"
        }
    }

    fun collectScheduledItems(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now()
    ): List<ScheduledMaintenanceItem> {
        return assets.flatMap { asset ->
            asset.maintenancePlans.map { plan ->
                val daysDelta = ChronoUnit.DAYS.between(today, plan.nextDueDate)
                ScheduledMaintenanceItem(
                    assetId = asset.id,
                    assetName = asset.name,
                    assetBrandModel = "${asset.brand} ${asset.model}".trim(),
                    plan = plan,
                    urgency = classifyUrgency(plan.nextDueDate, today),
                    daysDelta = daysDelta,
                    dueLabel = formatDueLabel(plan.nextDueDate, today)
                )
            }
        }.sortedBy { it.daysDelta }
    }

    fun collectCompletedItems(assets: List<Asset>): List<CompletedMaintenanceItem> {
        return assets.flatMap { asset ->
            asset.maintenanceLogs.map { log ->
                CompletedMaintenanceItem(
                    assetId = asset.id,
                    assetName = asset.name,
                    log = log
                )
            }
        }.sortedByDescending { it.log.performedAt }
    }

    /**
     * Combina garantias vencendo em até 30 dias e manutenções atrasadas ou próximas,
     * ordenadas da maior para a menor urgência.
     */
    fun buildImmediateAttentionList(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now()
    ): List<AttentionItem> {
        val items = mutableListOf<AttentionItem>()

        for (asset in assets) {
            val warranty = WarrantyCalculator.evaluate(asset, today)
            if (warranty.status == WarrantyStatus.EXPIRING_SOON && warranty.daysRemaining != null) {
                items += AttentionItem.ExpiringWarranty(
                    assetId = asset.id,
                    assetName = asset.name,
                    title = "Garantia vencendo • ${asset.name}",
                    subtitle = "${warranty.countdownLabel} (${warranty.endDate?.let(WarrantyCalculator::formatDatePtBr).orEmpty()})",
                    daysRemaining = warranty.daysRemaining,
                    urgencyScore = warranty.daysRemaining,
                    isCritical = warranty.daysRemaining <= 7L
                )
            }

            for (plan in asset.maintenancePlans) {
                val daysDelta = ChronoUnit.DAYS.between(today, plan.nextDueDate)
                if (daysDelta <= DUE_SOON_WINDOW_DAYS) {
                    val isOverdue = daysDelta < 0L
                    items += AttentionItem.PendingMaintenance(
                        assetId = asset.id,
                        assetName = asset.name,
                        title = "${plan.title} • ${asset.name}",
                        subtitle = "${formatDueLabel(plan.nextDueDate, today)} (${WarrantyCalculator.formatDatePtBr(plan.nextDueDate)})",
                        plan = plan,
                        daysDelta = daysDelta,
                        // Manutenções atrasadas ficam no topo da fila de prioridade
                        urgencyScore = if (isOverdue) daysDelta - 100L else daysDelta,
                        isCritical = isOverdue || daysDelta <= 5L
                    )
                }
            }
        }

        return items.sortedBy { it.urgencyScore }
    }
}
