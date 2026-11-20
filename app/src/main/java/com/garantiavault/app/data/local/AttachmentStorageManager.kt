package com.garantiavault.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import com.garantiavault.app.domain.model.Attachment
import com.garantiavault.app.domain.model.AttachmentType
import com.garantiavault.app.domain.rules.CurrencyFormatter
import com.garantiavault.app.domain.rules.WarrantyCalculator
import java.io.File
import java.io.FileOutputStream
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

data class DemoReceiptSpec(
    val fileKey: String,
    val fileName: String,
    val storeName: String,
    val productName: String,
    val brandModel: String,
    val priceCents: Long,
    val purchaseDate: LocalDate,
    val invoiceKey: String
)

interface AttachmentStorage {
    fun ensureDemoReceipt(spec: DemoReceiptSpec): Attachment
    fun importFromUri(sourceUri: String, suggestedFileName: String? = null): Attachment
    fun resolveLocalFile(localUri: String): File?
}

/**
 * Gerencia armazenamento interno seguro dos anexos em `filesDir/attachments/`
 * e gera comprovantes visuais (DANFE) em PNG para itens de demonstração e OCR simulado.
 */
class AndroidAttachmentStorageManager(
    private val context: Context
) : AttachmentStorage {

    private val attachmentsDir: File
        get() = File(context.filesDir, "attachments").apply { mkdirs() }

    override fun ensureDemoReceipt(spec: DemoReceiptSpec): Attachment {
        val safeKey = spec.fileKey.replace("[^a-zA-Z0-9_-]".toRegex(), "_")
        val file = File(attachmentsDir, "danfe_$safeKey.png")
        if (!file.exists()) {
            renderDemoInvoicePng(file, spec)
        }
        return Attachment(
            id = "att_$safeKey",
            fileName = spec.fileName,
            fileType = AttachmentType.IMAGE,
            localUri = Uri.fromFile(file).toString(),
            uploadedAtIso = Instant.now().toString()
        )
    }

    override fun importFromUri(sourceUri: String, suggestedFileName: String?): Attachment {
        val parsedUri = Uri.parse(sourceUri)
        val resolvedName = suggestedFileName?.takeIf { it.isNotBlank() }
            ?: queryDisplayName(parsedUri)
            ?: "comprovante_${System.currentTimeMillis()}.jpg"

        val isPdf = resolvedName.endsWith(".pdf", ignoreCase = true) ||
            (context.contentResolver.getType(parsedUri)?.contains("pdf", ignoreCase = true) == true)
        val extension = if (isPdf) "pdf" else resolvedName.substringAfterLast('.', "jpg").lowercase()
        val uniqueId = UUID.randomUUID().toString()
        val destFile = File(attachmentsDir, "att_${uniqueId.take(8)}.$extension")

        runCatching {
            if (parsedUri.scheme == "file") {
                val src = File(parsedUri.path.orEmpty())
                if (src.exists() && src.absolutePath != destFile.absolutePath) {
                    src.copyTo(destFile, overwrite = true)
                }
            } else {
                context.contentResolver.openInputStream(parsedUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }
        }

        val finalUri = if (destFile.exists() && destFile.length() > 0L) {
            Uri.fromFile(destFile).toString()
        } else {
            sourceUri
        }

        return Attachment(
            id = uniqueId,
            fileName = resolvedName,
            fileType = if (isPdf) AttachmentType.PDF else AttachmentType.IMAGE,
            localUri = finalUri,
            uploadedAtIso = Instant.now().toString()
        )
    }

    override fun resolveLocalFile(localUri: String): File? {
        val uri = Uri.parse(localUri)
        if (uri.scheme == "file") {
            return File(uri.path.orEmpty()).takeIf { it.exists() }
        }
        val directFile = File(localUri)
        return directFile.takeIf { it.exists() }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun renderDemoInvoicePng(targetFile: File, spec: DemoReceiptSpec) {
        val width = 900
        val height = 1280
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Papel térmico / documento fiscal limpo
        canvas.drawColor(Color.parseColor("#FCFCFA"))

        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5C4E")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), 170f, headerPaint)

        val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSubtitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D9F2EC")
            textSize = 22f
        }
        canvas.drawText("DANFE • DOCUMENTO AUXILIAR DA NF-e", 48f, 76f, whiteTitle)
        canvas.drawText("Comprovante fiscal digital armazenado no GarantiaVault", 48f, 120f, whiteSubtitle)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5D1")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#52645F")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#17211F")
            textSize = 28f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val normalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A3633")
            textSize = 24f
        }
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D2A27")
            textSize = 21f
            typeface = Typeface.MONOSPACE
        }

        // Bloco Emitente
        val emitterRect = RectF(44f, 210f, width - 44f, 380f)
        canvas.drawRoundRect(emitterRect, 16f, 16f, borderPaint)
        canvas.drawText("EMITENTE / ESTABELECIMENTO", 72f, 256f, labelPaint)
        canvas.drawText(spec.storeName.uppercase(), 72f, 304f, bodyPaint)
        canvas.drawText("CNPJ: 12.345.678/0001-90 • Emissão: ${WarrantyCalculator.formatDatePtBr(spec.purchaseDate)}", 72f, 348f, normalPaint)

        // Bloco Chave de Acesso + Código de Barras simulado
        val keyRect = RectF(44f, 410f, width - 44f, 620f)
        canvas.drawRoundRect(keyRect, 16f, 16f, borderPaint)
        canvas.drawText("CHAVE DE ACESSO NF-e (44 DÍGITOS)", 72f, 456f, labelPaint)
        val formattedKey = spec.invoiceKey.chunked(4).joinToString(" ")
        canvas.drawText(formattedKey.take(29), 72f, 496f, monoPaint)
        canvas.drawText(formattedKey.drop(30), 72f, 526f, monoPaint)

        // Barras estilizadas
        val barPaint = Paint().apply { color = Color.parseColor("#1A2422") }
        var barX = 72f
        val seedDigits = spec.invoiceKey.filter { it.isDigit() }.ifEmpty { "3526011234567800019055001000045812" }
        var idx = 0
        while (barX < width - 84f) {
            val digit = seedDigits[idx % seedDigits.length].digitToInt()
            val barWidth = 3f + (digit % 4) * 2.2f
            canvas.drawRect(barX, 545f, barX + barWidth, 598f, barPaint)
            barX += barWidth + 4f + (digit % 3) * 2f
            idx++
        }

        // Bloco Produto e Valor
        val itemRect = RectF(44f, 650f, width - 44f, 960f)
        canvas.drawRoundRect(itemRect, 16f, 16f, borderPaint)
        canvas.drawText("DISCRIMINAÇÃO DO PRODUTO", 72f, 700f, labelPaint)
        canvas.drawText(spec.productName, 72f, 750f, bodyPaint)
        canvas.drawText("Modelo / Referência: ${spec.brandModel}", 72f, 795f, normalPaint)
        canvas.drawLine(72f, 830f, width - 72f, 830f, borderPaint)
        canvas.drawText("VALOR TOTAL DA NOTA", 72f, 878f, labelPaint)

        val totalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F5C4E")
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(CurrencyFormatter.formatBrl(spec.priceCents), 72f, 932f, totalPaint)

        // Rodapé informativo
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#647470")
            textSize = 20f
        }
        canvas.drawText("Documento ilustrativo para demonstração de arquivo fiscal e OCR.", 72f, 1050f, footerPaint)
        canvas.drawText("Autenticação eletrônica local • GarantiaVault", 72f, 1086f, footerPaint)

        FileOutputStream(targetFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 92, stream)
        }
        bitmap.recycle()
    }
}
