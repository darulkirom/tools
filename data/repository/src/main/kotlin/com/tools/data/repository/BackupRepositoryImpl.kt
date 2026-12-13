package com.tools.data.repository

import com.tools.core.common.IoDispatcher
import com.tools.core.database.BackupDao
import com.tools.core.database.BackupEntity
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.BackupException
import com.tools.domain.model.BackupFailure
import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupKind
import com.tools.domain.model.BackupRecord
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileRef
import com.tools.domain.repository.BackupRepository
import com.tools.domain.repository.FileAccessRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Backup disimpan sebagai `<id>.bak` di [directory]. File ditulis ke `<id>.tmp` lebih dulu
 * lalu di-rename, sehingga backup setengah jadi tidak pernah tercatat.
 */
@Singleton
class BackupRepositoryImpl @Inject constructor(
    private val dao: BackupDao,
    private val files: FileAccessRepository,
    @BackupDirectory private val directory: File,
    @IoDispatcher private val io: CoroutineDispatcher,
) : BackupRepository {

    override fun observeBackups(): Flow<List<BackupRecord>> =
        dao.observeAll().map { entities -> entities.mapNotNull { it.toRecord() } }

    override suspend fun createBackup(source: FileRef, kind: BackupKind): BackupRecord = withContext(io) {
        val metadata = files.metadata(source)
        if (metadata.isDirectory) {
            throw FileAccessException(FileFailure.IO, "Folder tidak bisa dibackup")
        }
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw FileAccessException(FileFailure.IO, "Folder backup tidak bisa dibuat")
        }
        if (metadata.sizeBytes > 0 && directory.usableSpace < metadata.sizeBytes + SPACE_MARGIN_BYTES) {
            throw FileAccessException(FileFailure.NO_SPACE, "Ruang penyimpanan tidak cukup")
        }

        val id = UUID.randomUUID().toString()
        val temporary = File(directory, "$id.tmp")
        val final = backupFile(id)
        val digest = MessageDigest.getInstance("SHA-256")
        var success = false
        try {
            val written = DigestOutputStream(FileOutputStream(temporary), digest).use { files.readTo(source, it) }
            if (!temporary.renameTo(final)) {
                throw FileAccessException(FileFailure.IO, "File backup tidak bisa difinalisasi")
            }
            val record = BackupRecord(
                id = id,
                originalName = metadata.name,
                source = source,
                createdAt = System.currentTimeMillis(),
                sizeBytes = written,
                sha256 = digest.digest().toHex(),
                kind = kind,
            )
            dao.insert(record.toEntity())
            success = true
            record
        } finally {
            if (!success) {
                temporary.delete()
                final.delete()
            }
        }
    }

    override suspend fun verify(backupId: String): BackupIntegrity = withContext(io) {
        val entity = dao.get(backupId) ?: throw BackupException(BackupFailure.NOT_FOUND)
        verifyEntity(entity)
    }

    override suspend fun restore(backupId: String, target: FileRef?) {
        withContext(io) {
            val entity = dao.get(backupId) ?: throw BackupException(BackupFailure.NOT_FOUND)
            when (verifyEntity(entity)) {
                BackupIntegrity.VALID -> Unit
                BackupIntegrity.MISSING ->
                    throw BackupException(BackupFailure.NOT_FOUND, "File backup hilang dari penyimpanan")
                BackupIntegrity.CORRUPTED -> throw BackupException(BackupFailure.CORRUPTED)
            }
            val record = entity.toRecord() ?: throw BackupException(BackupFailure.NOT_FOUND)
            val destination = target ?: record.source

            // Menimpa file asal: simpan kondisi saat ini dulu agar pemulihan bisa dibatalkan.
            if (target == null) preserveCurrent(destination)

            backupFile(entity.id).inputStream().use { files.writeFrom(destination, it) }

            val digest = MessageDigest.getInstance("SHA-256")
            files.readTo(destination, DigestOutputStream(NullOutputStream, digest))
            if (digest.digest().toHex() != entity.sha256) {
                throw BackupException(BackupFailure.WRITE_VERIFICATION_FAILED)
            }
        }
    }

    override suspend fun delete(backupId: String) {
        withContext(io) {
            dao.delete(backupId)
            backupFile(backupId).delete()
        }
    }

    private suspend fun preserveCurrent(destination: FileRef) {
        try {
            createBackup(destination, BackupKind.AUTO)
        } catch (e: FileAccessException) {
            // File asal sudah tidak ada: tidak ada yang perlu diselamatkan.
            if (e.failure != FileFailure.NOT_FOUND) throw e
        }
    }

    private fun verifyEntity(entity: BackupEntity): BackupIntegrity {
        val file = backupFile(entity.id)
        return when {
            !file.isFile -> BackupIntegrity.MISSING
            file.length() != entity.sizeBytes -> BackupIntegrity.CORRUPTED
            sha256Of(file) != entity.sha256 -> BackupIntegrity.CORRUPTED
            else -> BackupIntegrity.VALID
        }
    }

    private fun backupFile(id: String): File = File(directory, "$id.bak")

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().toHex()
    }

    private fun BackupRecord.toEntity() = BackupEntity(
        id = id,
        originalName = originalName,
        sourceMethod = source.method.name,
        sourceLocation = source.location,
        createdAt = createdAt,
        sizeBytes = sizeBytes,
        sha256 = sha256,
        kind = kind.name,
    )

    private fun BackupEntity.toRecord(): BackupRecord? {
        val method = AccessMethod.entries.firstOrNull { it.name == sourceMethod } ?: return null
        val backupKind = BackupKind.entries.firstOrNull { it.name == kind } ?: return null
        return BackupRecord(
            id = id,
            originalName = originalName,
            source = FileRef(method, sourceLocation),
            createdAt = createdAt,
            sizeBytes = sizeBytes,
            sha256 = sha256,
            kind = backupKind,
        )
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private object NullOutputStream : OutputStream() {
        override fun write(b: Int) = Unit

        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }

    private companion object {
        const val BUFFER_SIZE = 16 * 1024
        const val SPACE_MARGIN_BYTES = 8L * 1024 * 1024
    }
}
