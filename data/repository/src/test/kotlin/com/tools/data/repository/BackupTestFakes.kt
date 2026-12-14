package com.tools.data.repository

import com.tools.core.database.BackupDao
import com.tools.core.database.BackupEntity
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import com.tools.domain.repository.FileAccessRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.InputStream
import java.io.OutputStream

class FakeBackupDao : BackupDao {
    private val rows = MutableStateFlow<List<BackupEntity>>(emptyList())

    override fun observeAll(): Flow<List<BackupEntity>> = rows

    override suspend fun get(id: String): BackupEntity? = rows.value.firstOrNull { it.id == id }

    override suspend fun insert(entity: BackupEntity) {
        rows.value = rows.value.filterNot { it.id == entity.id } + entity
    }

    override suspend fun delete(id: String) {
        rows.value = rows.value.filterNot { it.id == id }
    }
}

/** File system palsu di memori: ref ke isi file. */
class FakeFileAccess : FileAccessRepository {
    private val store = mutableMapOf<FileRef, ByteArray>()

    fun put(ref: FileRef, bytes: ByteArray) {
        store[ref] = bytes
    }

    fun remove(ref: FileRef) {
        store.remove(ref)
    }

    fun bytes(ref: FileRef): ByteArray? = store[ref]

    override suspend fun metadata(ref: FileRef): FileMetadata {
        val bytes = store[ref] ?: throw FileAccessException(FileFailure.NOT_FOUND)
        return FileMetadata(ref, "save.dat", bytes.size.toLong(), 1L, null, false)
    }

    override suspend fun readTo(ref: FileRef, output: OutputStream): Long {
        val bytes = store[ref] ?: throw FileAccessException(FileFailure.NOT_FOUND)
        output.write(bytes)
        return bytes.size.toLong()
    }

    override suspend fun writeFrom(ref: FileRef, input: InputStream): Long {
        val bytes = input.readBytes()
        store[ref] = bytes
        return bytes.size.toLong()
    }

    override suspend fun list(directory: FileRef): List<FileMetadata> = error("tidak dipakai")

    override suspend fun copy(from: FileRef, to: FileRef): Long = error("tidak dipakai")

    override suspend fun readBytes(ref: FileRef, maxBytes: Long): ByteArray = error("tidak dipakai")

    override suspend fun writeBytes(ref: FileRef, bytes: ByteArray) = error("tidak dipakai")

    override fun persistPermission(ref: FileRef) = Unit

    override fun releasePermission(ref: FileRef) = Unit

    override suspend fun persistedGrants(): List<FileMetadata> = emptyList()
}
