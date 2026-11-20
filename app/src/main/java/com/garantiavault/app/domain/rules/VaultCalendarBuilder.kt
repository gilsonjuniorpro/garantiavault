package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

enum class VaultEventType(val labelPt: String) {
    WARRANTY_EXPIRY("Garantia"),
    INSURANCE_RENEWAL("Seguro"),
    MAINTENANCE_DUE("Manutenção")
}

data class VaultCalendarEvent(
    val id: String,
    val assetId: String,
    val assetName: String,
    val type: VaultEventType,
    val title: String,
    val date: LocalDate,
    val daysDelta: Long,
    val isOverdue: Boolean
)

data class VaultCalendarMonthSection(
    val yearMonth: YearMonth,
    val headerPt: String,
    val events: List<VaultCalendarEvent>
)

/**
 * Merges warranty expirations, insurance renewals, and recurring maintenance due dates
 * into a unified chronological monthly agenda.
 */
object VaultCalendarBuilder {

    private val monthNamesPt = arrayOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    )

    fun build(
        assets: List<Asset>,
        filterType: VaultEventType? = null,
        today: LocalDate = LocalDate.now()
    ): List<VaultCalendarMonthSection> {
        val events = mutableListOf<VaultCalendarEvent>()

        for (asset in assets) {
            val warranty = WarrantyCalculator.evaluate(asset, today)
            val endDate = warranty.endDate
            if (endDate != null &&
                (warranty.status == WarrantyStatus.ACTIVE || warranty.status == WarrantyStatus.EXPIRING_SOON)
            ) {
                val delta = ChronoUnit.DAYS.between(today, endDate)
                events += VaultCalendarEvent(
                    id = "cal_w_${asset.id}",
                    assetId = asset.id,
                    assetName = asset.name,
                    type = VaultEventType.WARRANTY_EXPIRY,
                    title = "Fim da garantia • ${asset.name}",
                    date = endDate,
                    daysDelta = delta,
                    isOverdue = delta < 0L
                )
            }

            asset.insurancePolicy?.let { policy ->
                val delta = ChronoUnit.DAYS.between(today, policy.coverageEndDate)
                events += VaultCalendarEvent(
                    id = "cal_i_${asset.id}",
                    assetId = asset.id,
                    assetName = asset.name,
                    type = VaultEventType.INSURANCE_RENEWAL,
                    title = "Renovação de seguro (${policy.insurerName}) • ${asset.name}",
                    date = policy.coverageEndDate,
                    daysDelta = delta,
                    isOverdue = delta < 0L
                )
            }

            for (plan in asset.maintenancePlans) {
                val delta = ChronoUnit.DAYS.between(today, plan.nextDueDate)
                events += VaultCalendarEvent(
                    id = "cal_m_${plan.id}",
                    assetId = asset.id,
                    assetName = asset.name,
                    type = VaultEventType.MAINTENANCE_DUE,
                    title = "${plan.title} • ${asset.name}",
                    date = plan.nextDueDate,
                    daysDelta = delta,
                    isOverdue = delta < 0L
                )
            }
        }

        val filtered = if (filterType == null) events else events.filter { it.type == filterType }

        return filtered
            .sortedBy { it.date }
            .groupBy { YearMonth.from(it.date) }
            .entries
            .sortedBy { it.key }
            .map { (ym, monthEvents) ->
                VaultCalendarMonthSection(
                    yearMonth = ym,
                    headerPt = "${monthNamesPt[ym.monthValue - 1]} ${ym.year}",
                    events = monthEvents
                )
            }
    }
}
