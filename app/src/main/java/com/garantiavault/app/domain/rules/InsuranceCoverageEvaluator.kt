package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.InsurancePolicy
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class InsuranceStatus(val displayNamePt: String) {
    ACTIVE("Apólice ativa"),
    EXPIRING_SOON("Renovação próxima"),
    EXPIRED("Apólice vencida"),
    UNINSURED("Sem seguro")
}

data class InsuranceEvaluation(
    val status: InsuranceStatus,
    val daysRemaining: Long?,
    val labelPt: String
)

object InsuranceCoverageEvaluator {

    private const val RENEWAL_WINDOW_DAYS = 30L

    fun evaluate(policy: InsurancePolicy?, today: LocalDate = LocalDate.now()): InsuranceEvaluation {
        if (policy == null) {
            return InsuranceEvaluation(
                status = InsuranceStatus.UNINSURED,
                daysRemaining = null,
                labelPt = "Sem seguro cadastrado"
            )
        }

        val days = ChronoUnit.DAYS.between(today, policy.coverageEndDate)
        return when {
            days < 0L -> InsuranceEvaluation(
                status = InsuranceStatus.EXPIRED,
                daysRemaining = days,
                labelPt = "Vencida há ${abs(days)} dia(s)"
            )
            days <= RENEWAL_WINDOW_DAYS -> InsuranceEvaluation(
                status = InsuranceStatus.EXPIRING_SOON,
                daysRemaining = days,
                labelPt = if (days == 0L) "Vence hoje" else "Renovar em $days dia(s)"
            )
            else -> InsuranceEvaluation(
                status = InsuranceStatus.ACTIVE,
                daysRemaining = days,
                labelPt = "Vigente até ${WarrantyCalculator.formatDatePtBr(policy.coverageEndDate)}"
            )
        }
    }

    fun totalInsuredPatrimonyCents(assets: List<Asset>, today: LocalDate = LocalDate.now()): Long {
        return assets
            .filter { asset ->
                val status = evaluate(asset.insurancePolicy, today).status
                status == InsuranceStatus.ACTIVE || status == InsuranceStatus.EXPIRING_SOON
            }
            .sumOf { it.purchasePriceCents }
    }
}
