package com.garantiavault.app.data.local

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.garantiavault.app.domain.model.AttachmentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AndroidAttachmentStorageInstrumentedTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun rendersValidDemoDanfePngIntoInternalAttachmentsDirectory() {
        val manager = AndroidAttachmentStorageManager(context)
        val attachment = manager.ensureDemoReceipt(
            DemoReceiptSpec(
                fileKey = "test_danfe_receipt",
                fileName = "NF-e_Test.png",
                storeName = "Fast Shop",
                productName = "Smart TV 55",
                brandModel = "Samsung QLED",
                priceCents = 369_900L,
                purchaseDate = LocalDate.of(2026, 5, 10),
                invoiceKey = "35260512345678000190550010001234567890123456"
            )
        )

        assertEquals(AttachmentType.IMAGE, attachment.fileType)
        val resolved = manager.resolveLocalFile(attachment.localUri)
        assertNotNull(resolved)
        assertTrue(resolved!!.exists())
        assertTrue(resolved.length() > 1_000L)

        val bitmap = BitmapFactory.decodeFile(resolved.absolutePath)
        assertNotNull(bitmap)
        assertEquals(900, bitmap.width)
        assertEquals(1280, bitmap.height)
        bitmap.recycle()
    }

    @Test
    fun importsExternalFileUriIntoInternalStorage() {
        val manager = AndroidAttachmentStorageManager(context)
        val sourceFile = File(context.cacheDir, "sample_invoice_import.pdf")
        sourceFile.writeBytes("%PDF-1.4\n%test\n".toByteArray())

        val imported = manager.importFromUri(
            sourceUri = Uri.fromFile(sourceFile).toString(),
            suggestedFileName = "nota_fiscal_test.pdf"
        )

        assertEquals(AttachmentType.PDF, imported.fileType)
        assertEquals("nota_fiscal_test.pdf", imported.fileName)
        val storedFile = manager.resolveLocalFile(imported.localUri)
        assertNotNull(storedFile)
        assertTrue(storedFile!!.absolutePath.contains("attachments"))
        assertTrue(storedFile.length() > 0L)
    }
}
