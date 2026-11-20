package com.garantiavault.app.data.local

import com.garantiavault.app.domain.repository.AssetRepository

/**
 * Exports and imports complete versioned JSON backups of the user's vault.
 */
class VaultBackupService(
    private val repository: AssetRepository
) {
    suspend fun exportBackupJson(): String {
        val assets = repository.list()
        return VaultJsonCodec.encode(assets)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        val decoded = VaultJsonCodec.decode(rawJson)
        return decoded.fold(
            onSuccess = { assets ->
                runCatching {
                    repository.replaceAll(assets)
                    assets.size
                }
            },
            onFailure = { Result.failure(it) }
        )
    }
}
