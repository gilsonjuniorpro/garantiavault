package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs

data class WarrantySummary(
    val status: WarrantyStatus,
    val totalMonths: Int,
    val endDate: LocalDate?,
    val daysRemaining: Long?,
    val consumedFraction: Float,
    val countdownLabel: String
)

object WarrantyCalculator {

    private const val EXPIRING_SOON_THRESHOLD_DAYS = 30L
    private val ptBrDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")

    fun evaluate(asset: Asset, today: LocalDate = LocalDate.now()): WarrantySummary {
        return evaluate(
            purchaseDate = asset.purchaseDate,
            manufacturerWarrantyMonths = asset.manufacturerWarrantyMonths,
            extendedWarrantyMonths = asset.extendedWarrantyMonths,
            today = today
        )
    }

    fun evaluate(
        purchaseDate: LocalDate,
        manufacturerWarrantyMonths: Int,
        extendedWarrantyMonths: Int,
        today: LocalDate = LocalDate.now()
    ): WarrantySummary {
        val safeManufacturer = manufacturerWarrantyMonths.coerceAtLeast(0)
        val safeExtended = extendedWarrantyMonths.coerceAtLeast(0)
        val totalMonths = safeManufacturer + safeExtended

        if (totalMonths == 0) {
            return WarrantySummary(
                status = WarrantyStatus.NONE,
                totalMonths = 0,
                endDate = null,
                daysRemaining = null,
                consumedFraction = 0f,
                countdownLabel = "Sem garantia cadastrada"
            )
        }

        val endDate = purchaseDate.plusMonths(totalMonths.toLong())
        val daysRemaining = ChronoUnit.DAYS.between(today, endDate)

        val status = when {
            today.isAfter(endDate) -> WarrantyStatus.EXPIRED
            daysRemaining <= EXPIRING_SOON_THRESHOLD_DAYS -> WarrantyStatus.EXPIRING_SOON
            else -> WarrantyStatus.ACTIVE
        }

        val totalDays = ChronoUnit.DAYS.between(purchaseDate, endDate).coerceAtLeast(1L)
        val elapsedDays = ChronoUnit.DAYS.between(purchaseDate, today)
        val consumedFraction = (elapsedDays.toFloat() / totalDays.toFloat()).coerceIn(0f, 1f)

        val label = formatCountdownLabel(status, daysRemaining)

        return WarrantySummary(
            status = status,
            totalMonths = totalMonths,
            endDate = endDate,
            daysRemaining = daysRemaining,
            consumedFraction = consumedFraction,
            countdownLabel = label
        )
    }

    fun formatDatePtBr(date: LocalDate): String = date.format(ptBrDateFormatter)

    private fun formatCountdownLabel(status: WarrantyStatus, daysRemaining: Long): String {
        return when (status) {
            WarrantyStatus.NONE -> "Sem garantia cadastrada"
            WarrantyStatus.EXPIRED -> {
                val overdueDays = abs(daysRemaining)
                when (overdueDays) {
                    1L -> "Expirada há 1 dia"
                    else -> "Expirada há $overdueDays dias"
                }
            }
            WarrantyStatus.EXPIRING_SOON -> when (daysRemaining) {
                0L -> "Vence hoje"
                1L -> "Falta 1 dia"
                else -> "Faltam $daysRemaining dias"
            }
            WarrantyStatus.ACTIVE -> when {
                daysRemaining >= 365L -> {
                    val years = daysRemaining / 365L
                    val remainingMonths = (daysRemaining % 365L) / 30L
                    val yearText = if (years == 1L) "1 ano" else "$years anos"
                    if (remainingMonths > 0L) {
                        val monthText = if (remainingMonths == 1L) "1 mês" else "$remainingMonths meses"
                        "Faltam $yearText e $monthText"
                    } else {
                        "Faltam $yearText"
                    }
                }
                daysRemaining >= 60L -> {
                    val months = daysRemaining / 30L
                    "Faltam $months meses"
                }
                else -> "Faltam $daysRemaining dias"
            }
        }
    }
}
