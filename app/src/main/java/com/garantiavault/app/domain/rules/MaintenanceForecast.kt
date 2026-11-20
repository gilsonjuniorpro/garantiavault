package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import java.time.LocalDate
import java.time.YearMonth

data class MonthlyForecastPoint(
    val yearMonth: YearMonth,
    val labelPt: String,
    val estimatedCostCents: Long,
    val scheduledCount: Int
)

/**
 * Projects estimated preventive maintenance expenses across the upcoming [monthsAhead] months
 * based on active recurring plans and their intervals.
 */
object MaintenanceForecast {

    private val shortMonthsPt = arrayOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )

    fun project(
        assets: List<Asset>,
        today: LocalDate = LocalDate.now(),
        monthsAhead: Int = 12
    ): List<MonthlyForecastPoint> {
        val safeMonths = monthsAhead.coerceIn(1, 24)
        val startMonth = YearMonth.from(today)
        val buckets = LinkedHashMap<YearMonth, Pair<Long, Int>>()

        for (offset in 0 until safeMonths) {
            val ym = startMonth.plusMonths(offset.toLong())
            buckets[ym] = 0L to 0
        }

        val endBoundary = startMonth.plusMonths((safeMonths - 1).toLong()).atEndOfMonth()

        for (asset in assets) {
            for (plan in asset.maintenancePlans) {
                val interval = plan.intervalMonths.coerceAtLeast(1).toLong()
                val estCost = plan.estimatedCostCents ?: 0L
                var occurrence = plan.nextDueDate

                // Overdue plans are projected into the current month as immediate spend
                if (occurrence.isBefore(today)) {
                    val current = buckets[startMonth] ?: (0L to 0)
                    buckets[startMonth] = (current.first + estCost) to (current.second + 1)
                    occurrence = today.plusMonths(interval)
                }

                while (!occurrence.isAfter(endBoundary)) {
                    val ym = YearMonth.from(occurrence)
                    val existing = buckets[ym]
                    if (existing != null) {
                        buckets[ym] = (existing.first + estCost) to (existing.second + 1)
                    }
                    occurrence = occurrence.plusMonths(interval)
                }
            }
        }

        return buckets.map { (ym, totals) ->
            MonthlyForecastPoint(
                yearMonth = ym,
                labelPt = shortMonthsPt[ym.monthValue - 1],
                estimatedCostCents = totals.first,
                scheduledCount = totals.second
            )
        }
    }
}
