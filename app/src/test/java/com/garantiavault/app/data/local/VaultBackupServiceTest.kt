package com.garantiavault.app.data.local

import com.garantiavault.app.data.network.LatencyMode
import com.garantiavault.app.data.network.MockNetworkSimulator
import com.garantiavault.app.data.repository.MockAssetRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

class VaultBackupServiceTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val fixedToday = LocalDate.of(2026, 6, 15)

    private fun createRepo(name: String): MockAssetRepository {
        return MockAssetRepository(
            localStore = JsonFileAssetStore(File(tempFolder.root, name)),
            networkSimulator = MockNetworkSimulator(LatencyMode.INSTANT),
            todayProvider = { fixedToday }
        )
    }

    @Test
    fun `exports and restores full vault snapshot without losing assets`() = runTest {
        val sourceRepo = createRepo("source.json")
        val service = VaultBackupService(sourceRepo)

        val backupJson = service.exportBackupJson()
        assertTrue(backupJson.contains("\"schemaVersion\": 1"))
        assertTrue(backupJson.contains("MacBook Air M3"))

        sourceRepo.delete("asset-macbook-m3")
        assertEquals(7, sourceRepo.list().size)

        val restoreResult = service.importBackupJson(backupJson)
        assertTrue(restoreResult.isSuccess)
        assertEquals(8, restoreResult.getOrNull())
        assertEquals(8, sourceRepo.list().size)
    }

    @Test
    fun `rejects corrupted json and unsupported schema versions`() = runTest {
        val repo = createRepo("corrupt.json")
        val service = VaultBackupService(repo)

        val badJson = service.importBackupJson("{ not valid json")
        assertTrue(badJson.isFailure)

        val futureSchema = service.importBackupJson("""{"schemaVersion": 99, "assets": []}""")
        assertTrue(futureSchema.isFailure)
        assertEquals(8, repo.list().size)
    }
}
