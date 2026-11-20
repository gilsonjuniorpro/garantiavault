package com.garantiavault.app.data.pdf

import android.graphics.pdf.PdfRenderer
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.garantiavault.app.data.local.AndroidAttachmentStorageManager
import com.garantiavault.app.data.seed.SeedDataProvider
import com.garantiavault.app.domain.model.MaintenanceLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class AssetDossierPdfGeneratorInstrumentedTest {

    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun generatesSinglePageReadablePdfViaFileProvider() {
        val storage = AndroidAttachmentStorageManager(context)
        val generator = AssetDossierPdfGenerator(context, storage)
        val today = LocalDate.of(2026, 11, 20)
        val macbook = SeedDataProvider.createInitialAssets(today, storage).first()

        val uri = generator.generateDossierUri(macbook, today)
        assertTrue(uri.toString().contains(".fileprovider"))

        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
        assertNotNull(pfd)
        pfd!!.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                assertEquals(1, renderer.pageCount)
            }
        }
    }

    @Test
    fun generatesTwoPagePdfWhenMaintenanceHistoryExceedsFiveEntries() {
        val storage = AndroidAttachmentStorageManager(context)
        val generator = AssetDossierPdfGenerator(context, storage)
        val today = LocalDate.of(2026, 11, 20)
        val baseAsset = SeedDataProvider.createInitialAssets(today, storage).first()

        val manyLogs = (1..7).map { idx ->
            MaintenanceLog(
                id = "log_extra_$idx",
                title = "Preventive check #$idx",
                performedAt = today.minusMonths(idx.toLong()),
                costCents = 15_000L * idx,
                providerName = "Authorized Center",
                notes = "Routine inspection note #$idx"
            )
        }
        val uri = generator.generateDossierUri(baseAsset.copy(maintenanceLogs = manyLogs), today)

        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
        assertNotNull(pfd)
        pfd!!.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                assertEquals(2, renderer.pageCount)
            }
        }
    }
}
