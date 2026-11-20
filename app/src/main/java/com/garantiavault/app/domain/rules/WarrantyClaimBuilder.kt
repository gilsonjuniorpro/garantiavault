package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.WarrantyStatus
import java.time.LocalDate

data class WarrantyClaimPackage(
    val checklist: List<String>,
    val sacMessage: String
)

object WarrantyClaimBuilder {

    fun build(asset: Asset, today: LocalDate = LocalDate.now()): WarrantyClaimPackage {
        val summary = WarrantyCalculator.evaluate(asset, today)
        val purchaseDateFormatted = WarrantyCalculator.formatDatePtBr(asset.purchaseDate)
        val endDateFormatted = summary.endDate?.let(WarrantyCalculator::formatDatePtBr) ?: "Não aplicável"

        val statusDescription = when (summary.status) {
            WarrantyStatus.ACTIVE -> "Vigente até $endDateFormatted (${summary.countdownLabel})"
            WarrantyStatus.EXPIRING_SOON -> "Vigente (atenção: vence em breve — $endDateFormatted)"
            WarrantyStatus.EXPIRED -> "Prazo contratual encerrado em $endDateFormatted (${summary.countdownLabel})"
            WarrantyStatus.NONE -> "Sem cobertura contratual registrada"
        }

        val warrantyBreakdown = buildString {
            append("${asset.manufacturerWarrantyMonths} meses de fabricante")
            if (asset.extendedWarrantyMonths > 0) {
                append(" + ${asset.extendedWarrantyMonths} meses de garantia estendida")
            }
        }

        val checklist = listOf(
            "Separar a Nota Fiscal eletrônica (NF-e / DANFE) em anexo (${asset.attachments.size} documento(s) no cofre)",
            "Conferir o número de série na etiqueta física do equipamento (${asset.serialNumber ?: "não informado"})",
            "Registrar fotos ou vídeo curto demonstrando o defeito apresentado",
            "Anotar o protocolo de atendimento do SAC (prazo legal de solução de até 30 dias — CDC Art. 18)",
            "Exportar o Dossiê em PDF para envio rápido à assistência autorizada"
        )

        val sacMessage = buildString {
            appendLine("Olá! Gostaria de abrir um chamado de assistência técnica / acionamento de garantia para o produto abaixo:")
            appendLine()
            appendLine("• Produto: ${asset.name}")
            appendLine("• Marca / Modelo: ${asset.brand} ${asset.model}")
            appendLine("• Número de Série: ${asset.serialNumber ?: "Não informado"}")
            appendLine("• Data da Compra: $purchaseDateFormatted")
            appendLine("• Valor Pago: ${CurrencyFormatter.formatBrl(asset.purchasePriceCents)}")
            appendLine("• Loja / Vendedor: ${asset.storeName}")
            appendLine("• Nota Fiscal / Chave NF-e: ${asset.invoiceNumber ?: "Não informada"}")
            appendLine("• Cobertura: $warrantyBreakdown")
            appendLine("• Situação da Garantia: $statusDescription")
            appendLine()
            append("Aguardo orientações sobre os próximos passos e número de protocolo. Tenho a nota fiscal disponível para envio imediato.")
        }

        return WarrantyClaimPackage(
            checklist = checklist,
            sacMessage = sacMessage
        )
    }
}
