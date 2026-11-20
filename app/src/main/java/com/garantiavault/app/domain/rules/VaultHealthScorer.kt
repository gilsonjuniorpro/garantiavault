package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import java.time.LocalDate

data class HealthActionTip(
    val assetId: String,
    val assetName: String,
    val messagePt: String
)

data class VaultHealthReport(
    val score: Int,
    val gradeLabelPt: String,
    val receiptsCoveragePercent: Int,
    val serialsCoveragePercent: Int,
    val maintenanceCompliancePercent: Int,
    val invoiceNumbersCoveragePercent: Int,
    val actionTips: List<HealthActionTip>
)

/**
 * Evaluates vault documentation and maintenance readiness on a 0–100 scale
 * and surfaces concrete next actions to strengthen warranty claim readiness.
 */
object VaultHealthScorer {

    fun evaluate(assets: List<Asset>, today: LocalDate = LocalDate.now()): VaultHealthReport {
        if (assets.isEmpty()) {
            return VaultHealthReport(
                score = 0,
                gradeLabelPt = "Cofre vazio",
                receiptsCoveragePercent = 0,
                serialsCoveragePercent = 0,
                maintenanceCompliancePercent = 100,
                invoiceNumbersCoveragePercent = 0,
                actionTips = emptyList()
            )
        }

        val total = assets.size.toDouble()
        val withReceipts = assets.count { it.attachments.isNotEmpty() }
        val withSerials = assets.count { !it.serialNumber.isNullOrBlank() }
        val withInvoices = assets.count { !it.invoiceNumber.isNullOrBlank() }

        val scheduled = MaintenanceRules.collectScheduledItems(assets, today)
        val overduePlans = scheduled.filter { it.urgency == MaintenanceUrgency.OVERDUE }
        val compliancePct = if (scheduled.isEmpty()) {
            100
        } else {
            (((scheduled.size - overduePlans.size).toDouble() / scheduled.size.toDouble()) * 100.0)
                .toInt()
                .coerceIn(0, 100)
        }

        val receiptsPct = ((withReceipts / total) * 100.0).toInt().coerceIn(0, 100)
        val serialsPct = ((withSerials / total) * 100.0).toInt().coerceIn(0, 100)
        val invoicesPct = ((withInvoices / total) * 100.0).toInt().coerceIn(0, 100)

        // Weighted readiness score: receipts 35%, maintenance 30%, invoice numbers 20%, serials 15%
        val weighted = (receiptsPct * 0.35 + compliancePct * 0.30 + invoicesPct * 0.20 + serialsPct * 0.15)
            .toInt()
            .coerceIn(0, 100)

        val grade = when {
            weighted >= 85 -> "Excelente proteção"
            weighted >= 65 -> "Boa organização"
            weighted >= 45 -> "Pode melhorar"
            else -> "Atenção recomendada"
        }

        val tips = mutableListOf<HealthActionTip>()
        overduePlans.forEach { item ->
            tips += HealthActionTip(
                assetId = item.assetId,
                assetName = item.assetName,
                messagePt = "Concluir manutenção atrasada: ${item.plan.title}"
            )
        }
        assets.filter { it.attachments.isEmpty() }.take(4).forEach { asset ->
            tips += HealthActionTip(
                assetId = asset.id,
                assetName = asset.name,
                messagePt = "Anexar foto ou PDF da nota fiscal"
            )
        }
        assets.filter { it.serialNumber.isNullOrBlank() }.take(3).forEach { asset ->
            tips += HealthActionTip(
                assetId = asset.id,
                assetName = asset.name,
                messagePt = "Informar número de série para agilizar o SAC"
            )
        }

        return VaultHealthReport(
            score = weighted,
            gradeLabelPt = grade,
            receiptsCoveragePercent = receiptsPct,
            serialsCoveragePercent = serialsPct,
            maintenanceCompliancePercent = compliancePct,
            invoiceNumbersCoveragePercent = invoicesPct,
            actionTips = tips
        )
    }
}
