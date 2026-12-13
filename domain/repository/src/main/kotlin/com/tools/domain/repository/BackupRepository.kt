package com.tools.domain.repository

import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupKind
import com.tools.domain.model.BackupRecord
import com.tools.domain.model.FileRef
import kotlinx.coroutines.flow.Flow

interface BackupRepository {
    fun observeBackups(): Flow<List<BackupRecord>>

    /** Menyalin [source] ke penyimpanan backup internal beserta SHA-256 dan metadata. */
    suspend fun createBackup(source: FileRef, kind: BackupKind): BackupRecord

    suspend fun verify(backupId: String): BackupIntegrity

    /**
     * Memulihkan backup. [target] null berarti menimpa file asal; dalam kasus itu kondisi
     * file saat ini dibackup otomatis dulu. Backup yang rusak ditolak, dan hasil tulis
     * diverifikasi ulang dengan SHA-256.
     */
    suspend fun restore(backupId: String, target: FileRef?)

    suspend fun delete(backupId: String)
}
