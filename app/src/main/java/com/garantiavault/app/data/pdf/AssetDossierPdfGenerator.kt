package com.garantiavault.app.data.pdf

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.garantiavault.app.data.local.AttachmentStorage
import com.garantiavault.app.domain.model.Asset
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.model.WarrantyStatus
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.DepreciationEstimator
import com.garantiavault.app.domain.rules.NfeKeyValidator
import com.garantiavault.app.domain.rules.WarrantyCalculator
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate

/**
 * Gera dossiê executivo em PDF nativo (A4) via [PdfDocument], pronto para envio
 * a assistências técnicas ou seguradoras através do ShareSheet via FileProvider.
 */
class AssetDossierPdfGenerator(
    private val context: Context,
    private val attachmentStorage: AttachmentStorage
) {

    companion object {
        private const val PAGE_WIDTH = 595
        private const val PAGE_HEIGHT = 842
        private const val MARGIN = 36f
    }

    fun generateDossierUri(asset: Asset, today: LocalDate = LocalDate.now()): Uri {
        val document = PdfDocument()
        val pageInfo1 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page1 = document.startPage(pageInfo1)
        drawDossierPage(page1.canvas, asset, today)
        document.finishPage(page1)

        // Automatic Page 2 continuation when maintenance history exceeds Page 1 summary slots
        if (asset.maintenanceLogs.size > 5) {
            val pageInfo2 = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 2).create()
            val page2 = document.startPage(pageInfo2)
            drawExtendedHistoryPage(page2.canvas, asset, today)
            document.finishPage(page2)
        }

        val dossierDir = File(context.cacheDir, "dossiers").apply { mkdirs() }
        val slug = asset.name
            .lowercase()
            .replace("[^a-z0-9]+".toRegex(), "_")
            .trim('_')
            .take(36)
            .ifBlank { "bem" }
        val outputFile = File(dossierDir, "dossie_${slug}.pdf")

        FileOutputStream(outputFile).use { stream ->
            document.writeTo(stream)
        }
        document.close()

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )
    }

    private fun drawDossierPage(canvas: Canvas, asset: Asset, today: LocalDate) {
        val summary = WarrantyCalculator.evaluate(asset, today)

        // Cabeçalho institucional
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5C4E")
        }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 92f, headerBg)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D5F3EB")
            textSize = 11f
        }
        canvas.drawText("GarantiaVault • Dossiê do Bem", MARGIN, 42f, titlePaint)
        canvas.drawText(
            "Emitido em ${WarrantyCalculator.formatDatePtBr(today)} • Documento para assistência técnica e seguradora",
            MARGIN,
            66f,
            subtitlePaint
        )

        var y = 120f
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5C4E")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546460")
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16201E")
            textSize = 12f
        }
        val boldValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16201E")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CFDCD8")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F5FAF8")
            style = Paint.Style.FILL
        }

        // Cartão de Identificação do Bem
        val infoBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 168f)
        canvas.drawRoundRect(infoBox, 10f, 10f, cardFill)
        canvas.drawRoundRect(infoBox, 10f, 10f, cardBorder)

        canvas.drawText(asset.name, MARGIN + 14f, y + 26f, boldValuePaint)
        canvas.drawText(
            "${asset.brand} • ${asset.model}  |  Categoria: ${asset.category.displayNamePt}",
            MARGIN + 14f,
            y + 46f,
            valuePaint
        )

        val col1 = MARGIN + 14f
        val col2 = PAGE_WIDTH / 2f + 10f

        canvas.drawText("VALOR PAGO", col1, y + 74f, labelPaint)
        canvas.drawText(CurrencyFormatter.formatBrl(asset.purchasePriceCents), col1, y + 90f, valuePaint)

        canvas.drawText("DATA DA COMPRA", col2, y + 74f, labelPaint)
        canvas.drawText(WarrantyCalculator.formatDatePtBr(asset.purchaseDate), col2, y + 90f, valuePaint)

        canvas.drawText("LOJA / VENDEDOR", col1, y + 116f, labelPaint)
        canvas.drawText(asset.storeName.take(36), col1, y + 132f, valuePaint)

        canvas.drawText("NÚMERO DE SÉRIE", col2, y + 116f, labelPaint)
        canvas.drawText((asset.serialNumber ?: "Não informado").take(28), col2, y + 132f, valuePaint)

        canvas.drawText("NOTA FISCAL / CHAVE NF-e", col1, y + 150f, labelPaint)
        val formattedNfe = asset.invoiceNumber
            ?.let { NfeKeyValidator.parse(it)?.formattedKey ?: it }
            ?: "Não informada"
        canvas.drawText(formattedNfe.take(58), col1 + 142f, y + 150f, valuePaint)

        y += 182f

        // Resumo financeiro (TCO e Depreciação estimada)
        val depreciation = DepreciationEstimator.estimate(asset, today)
        val totalMaintenanceSpend = asset.maintenanceLogs.sumOf { it.costCents }
        val tcoCents = asset.purchasePriceCents + totalMaintenanceSpend
        canvas.drawText(
            "TCO: ${CurrencyFormatter.formatBrl(tcoCents)}  •  Valor estimado atual: ${CurrencyFormatter.formatBrl(depreciation.estimatedCurrentValueCents)} (${depreciation.retainedPercent}%)",
            MARGIN,
            y,
            labelPaint
        )
        y += 18f

        // Seção Cobertura de Garantia
        canvas.drawText("SITUAÇÃO DA GARANTIA", MARGIN, y, sectionPaint)
        y += 12f
        val warrantyBox = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f)
        canvas.drawRoundRect(warrantyBox, 10f, 10f, cardBorder)

        val statusColor = when (summary.status) {
            WarrantyStatus.ACTIVE -> Color.parseColor("#137D54")
            WarrantyStatus.EXPIRING_SOON -> Color.parseColor("#B45309")
            WarrantyStatus.EXPIRED -> Color.parseColor("#C62828")
            WarrantyStatus.NONE -> Color.parseColor("#52626D")
        }
        val statusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "${summary.status.displayNamePt.uppercase()} — ${summary.countdownLabel}",
            MARGIN + 14f,
            y + 24f,
            statusPaint
        )

        val endText = summary.endDate?.let(WarrantyCalculator::formatDatePtBr) ?: "Sem prazo cadastrado"
        canvas.drawText(
            "Fabricante: ${asset.manufacturerWarrantyMonths}m  •  Estendida: ${asset.extendedWarrantyMonths}m  •  Término: $endText",
            MARGIN + 14f,
            y + 44f,
            valuePaint
        )

        // Barra visual de progresso da garantia
        val trackLeft = MARGIN + 14f
        val trackRight = PAGE_WIDTH - MARGIN - 14f
        val trackTop = y + 58f
        val trackBottom = y + 68f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E1EAE6") }
        val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusColor }
        canvas.drawRoundRect(RectF(trackLeft, trackTop, trackRight, trackBottom), 5f, 5f, trackPaint)
        if (summary.totalMonths > 0) {
            val fillRight = trackLeft + (trackRight - trackLeft) * summary.consumedFraction.coerceIn(0.02f, 1f)
            canvas.drawRoundRect(RectF(trackLeft, trackTop, fillRight, trackBottom), 5f, 5f, progressPaint)
        }

        y += 106f

        // Seção Histórico e Planos de Manutenção
        val totalMaintenanceCents = asset.maintenanceLogs.sumOf { it.costCents }
        canvas.drawText(
            "MANUTENÇÕES (Total investido: ${CurrencyFormatter.formatBrl(totalMaintenanceCents)})",
            MARGIN,
            y,
            sectionPaint
        )
        y += 16f

        if (asset.maintenancePlans.isEmpty() && asset.maintenanceLogs.isEmpty()) {
            canvas.drawText("Nenhum plano ou registro de manutenção cadastrado para este bem.", MARGIN, y, valuePaint)
            y += 22f
        } else {
            if (asset.maintenancePlans.isNotEmpty()) {
                canvas.drawText("Planos recorrentes ativos:", MARGIN, y, labelPaint)
                y += 14f
                asset.maintenancePlans.take(4).forEach { plan ->
                    val due = WarrantyCalculator.formatDatePtBr(plan.nextDueDate)
                    canvas.drawText(
                        "• ${plan.title} (a cada ${plan.intervalMonths} meses) — Próxima: $due",
                        MARGIN + 6f,
                        y,
                        valuePaint
                    )
                    y += 16f
                }
                y += 6f
            }

            if (asset.maintenanceLogs.isNotEmpty()) {
                canvas.drawText("Histórico realizado:", MARGIN, y, labelPaint)
                y += 14f
                asset.maintenanceLogs.take(5).forEach { log ->
                    val date = WarrantyCalculator.formatDatePtBr(log.performedAt)
                    val provider = log.providerName?.let { " • $it" }.orEmpty()
                    val line = "• $date — ${log.title}$provider (${CurrencyFormatter.formatBrl(log.costCents)})"
                    canvas.drawText(line.take(86), MARGIN + 6f, y, valuePaint)
                    y += 16f
                }
            }
        }

        y += 14f

        // Seção Comprovantes Anexados
        canvas.drawText("COMPROVANTES ANEXADOS (${asset.attachments.size})", MARGIN, y, sectionPaint)
        y += 16f

        if (asset.attachments.isEmpty()) {
            canvas.drawText("Nenhum comprovante anexado até o momento.", MARGIN, y, valuePaint)
            y += 18f
        } else {
            asset.attachments.take(4).forEach { att ->
                val typeLabel = if (att.fileType == AttachmentType.PDF) "PDF" else "Imagem"
                canvas.drawText("• [${typeLabel}] ${att.fileName}", MARGIN + 6f, y, valuePaint)
                y += 16f
            }

            // Miniatura da primeira imagem anexada se houver espaço vertical suficiente
            val firstImage = asset.attachments.firstOrNull { it.fileType == AttachmentType.IMAGE }
            val imageFile = firstImage?.let { attachmentStorage.resolveLocalFile(it.localUri) }
            if (imageFile != null && y < PAGE_HEIGHT - 170f) {
                runCatching {
                    val bitmap = BitmapFactory.decodeFile(imageFile.absolutePath)
                    if (bitmap != null) {
                        val availableHeight = (PAGE_HEIGHT - 60f - y).coerceAtMost(140f)
                        val aspect = bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f)
                        val targetH = availableHeight
                        val targetW = (targetH * aspect).coerceAtMost(PAGE_WIDTH - MARGIN * 2f)
                        val destRect = RectF(MARGIN, y + 6f, MARGIN + targetW, y + 6f + targetH)
                        canvas.drawBitmap(bitmap, null, destRect, null)
                        canvas.drawRect(destRect, cardBorder)
                        bitmap.recycle()
                    }
                }
            }
        }

        // Rodapé da página
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7D79")
            textSize = 9f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 38f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 38f, cardBorder)
        canvas.drawText(
            "Gerado pelo aplicativo GarantiaVault — Cofre Digital de Garantias, Notas Fiscais e Manutenções",
            MARGIN,
            PAGE_HEIGHT - 22f,
            footerPaint
        )
    }

    private fun drawExtendedHistoryPage(canvas: Canvas, asset: Asset, today: LocalDate) {
        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F5C4E") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 64f, headerBg)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("GarantiaVault • Histórico Completo de Manutenções (${asset.name.take(32)})", MARGIN, 38f, titlePaint)

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#16201E")
            textSize = 11f
        }
        val notesPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546460")
            textSize = 10f
        }

        var y = 94f
        asset.maintenanceLogs.sortedByDescending { it.performedAt }.drop(5).forEach { log ->
            if (y > PAGE_HEIGHT - 60f) return@forEach
            val date = WarrantyCalculator.formatDatePtBr(log.performedAt)
            val provider = log.providerName?.let { " • $it" }.orEmpty()
            canvas.drawText(
                "• $date — ${log.title}$provider (${CurrencyFormatter.formatBrl(log.costCents)})".take(92),
                MARGIN,
                y,
                bodyPaint
            )
            y += 15f
            log.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                canvas.drawText("   Obs.: ${notes.take(86)}", MARGIN, y, notesPaint)
                y += 15f
            }
            y += 6f
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#6E7D79")
            textSize = 9f
        }
        canvas.drawText(
            "Página 2 • Emitido em ${WarrantyCalculator.formatDatePtBr(today)} • GarantiaVault",
            MARGIN,
            PAGE_HEIGHT - 22f,
            footerPaint
        )
    }
}
