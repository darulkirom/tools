package com.tools.domain.usecase

import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupKind
import com.tools.domain.model.BackupRecord
import com.tools.domain.model.FileRef
import com.tools.domain.repository.BackupRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ObserveBackupsUseCase @Inject constructor(
    private val repository: BackupRepository,
) {
    operator fun invoke(): Flow<List<BackupRecord>> = repository.observeBackups()
}

class CreateBackupUseCase @Inject constructor(
    private val repository: BackupRepository,
) {
    suspend operator fun invoke(source: FileRef, kind: BackupKind): BackupRecord =
        repository.createBackup(source, kind)
}

class VerifyBackupUseCase @Inject constructor(
    private val repository: BackupRepository,
) {
    suspend operator fun invoke(backupId: String): BackupIntegrity = repository.verify(backupId)
}

class RestoreBackupUseCase @Inject constructor(
    private val repository: BackupRepository,
) {
    suspend operator fun invoke(backupId: String, target: FileRef? = null) {
        repository.restore(backupId, target)
    }
}

class DeleteBackupUseCase @Inject constructor(
    private val repository: BackupRepository,
) {
    suspend operator fun invoke(backupId: String) {
        repository.delete(backupId)
    }
}
