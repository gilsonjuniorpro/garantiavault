package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.UserPreferences
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ReminderSeverity {
    CRITICAL,
    WARNING,
    INFO
}

data class ReminderAlert(
    val id: String,
    val assetId: String,
    val title: String,
    val body: String,
    val severity: ReminderSeverity,
    val daysDelta: Long
)

/**
 * Pure domain evaluator computing upcoming warranty and maintenance reminders
 * based on the user's configured lead-time window ([UserPreferences.warrantyAlertDays]).
 */
object WarrantyReminderEvaluator {

    fun evaluate(
        assets: List<Asset>,
        preferences: UserPreferences,
        today: LocalDate = LocalDate.now()
    ): List<ReminderAlert> {
        if (!preferences.remindersEnabled) return emptyList()

        val leadDays = preferences.warrantyAlertDays.toLong().coerceAtLeast(1L)
        val alerts = mutableListOf<ReminderAlert>()

        for (asset in assets) {
            val warranty = WarrantyCalculator.evaluate(asset, today)
            val days = warranty.daysRemaining
            if (days != null &&
                (warranty.status == WarrantyStatus.ACTIVE || warranty.status == WarrantyStatus.EXPIRING_SOON) &&
                days in 0L..leadDays
            ) {
                val severity = when {
                    days <= 7L -> ReminderSeverity.CRITICAL
                    days <= 30L -> ReminderSeverity.WARNING
                    else -> ReminderSeverity.INFO
                }
                alerts += ReminderAlert(
                    id = "rem_w_${asset.id}",
                    assetId = asset.id,
                    title = "Garantia vencendo: ${asset.name}",
                    body = "${warranty.countdownLabel}. Confira sua nota fiscal no cofre.",
                    severity = severity,
                    daysDelta = days
                )
            }

            for (plan in asset.maintenancePlans) {
                val delta = ChronoUnit.DAYS.between(today, plan.nextDueDate)
                if (delta <= leadDays) {
                    val severity = when {
                        delta < 0L -> ReminderSeverity.CRITICAL
                        delta <= 7L -> ReminderSeverity.WARNING
                        else -> ReminderSeverity.INFO
                    }
                    alerts += ReminderAlert(
                        id = "rem_m_${plan.id}",
                        assetId = asset.id,
                        title = "${plan.title} — ${asset.name}",
                        body = MaintenanceRules.formatDueLabel(plan.nextDueDate, today),
                        severity = severity,
                        daysDelta = delta
                    )
                }
            }
        }

        return alerts.sortedBy { it.daysDelta }
    }
}
