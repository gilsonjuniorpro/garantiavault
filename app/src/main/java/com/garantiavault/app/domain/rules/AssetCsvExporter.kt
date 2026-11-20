package com.garantiavault.app.domain.rules

import com.garantiavault.app.domain.model.Asset
import java.time.LocalDate

/**
 * Generates an RFC 4180 compliant UTF-8 CSV spreadsheet (with BOM for Excel compatibility)
 * summarizing all assets, warranty expirations, and maintenance spend.
 */
object AssetCsvExporter {

    private const val UTF8_BOM = "\uFEFF"

    private val headers = listOf(
        "Nome",
        "Marca",
        "Modelo",
        "Categoria",
        "Data da Compra",
        "Valor Pago",
        "Loja",
        "Numero de Serie",
        "Nota Fiscal / NF-e",
        "Status Garantia",
        "Fim da Garantia",
        "Total Manutencoes",
        "Gasto em Manutencao"
    )

    fun export(assets: List<Asset>, today: LocalDate = LocalDate.now()): String {
        val builder = StringBuilder()
        builder.append(UTF8_BOM)
        builder.appendLine(headers.joinToString(",") { escapeCsv(it) })

        for (asset in assets) {
            val warranty = WarrantyCalculator.evaluate(asset, today)
            val maintenanceSpend = asset.maintenanceLogs.sumOf { it.costCents }
            val row = listOf(
                asset.name,
                asset.brand,
                asset.model,
                asset.category.displayNamePt,
                WarrantyCalculator.formatDatePtBr(asset.purchaseDate),
                CurrencyFormatter.formatBrl(asset.purchasePriceCents),
                asset.storeName,
                asset.serialNumber.orEmpty(),
                asset.invoiceNumber.orEmpty(),
                warranty.status.displayNamePt,
                warranty.endDate?.let(WarrantyCalculator::formatDatePtBr) ?: "Sem garantia",
                asset.maintenanceLogs.size.toString(),
                CurrencyFormatter.formatBrl(maintenanceSpend)
            )
            builder.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        return builder.toString()
    }

    internal fun escapeCsv(value: String): String {
        val needsQuoting = value.contains(',') ||
            value.contains('"') ||
            value.contains('\n') ||
            value.contains('\r')
        if (!needsQuoting) return value
        return "\"${value.replace("\"", "\"\"")}\""
    }
}
