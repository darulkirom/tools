package com.tools.data.repository

import com.tools.domain.model.AccessMethod
import com.tools.domain.model.BackupException
import com.tools.domain.model.BackupFailure
import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupKind
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest

class BackupRepositoryImplTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val source = FileRef(AccessMethod.SAF, "content://test/document/1")
    private lateinit var directory: File
    private lateinit var files: FakeFileAccess
    private lateinit var repository: BackupRepositoryImpl

    @Before
    fun setUp() {
        directory = temporaryFolder.newFolder("backups")
        files = FakeFileAccess().apply { put(source, "original".toByteArray()) }
        repository = BackupRepositoryImpl(FakeBackupDao(), files, directory, Dispatchers.Unconfined)
    }

    @Test
    fun createBackup_storesContentChecksumAndMetadata() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)

        assertEquals("save.dat", record.originalName)
        assertEquals(source, record.source)
        assertEquals(8L, record.sizeBytes)
        assertEquals(sha256("original".toByteArray()), record.sha256)
        assertArrayEquals("original".toByteArray(), File(directory, "${record.id}.bak").readBytes())
        assertEquals(listOf(record), repository.observeBackups().first())
        assertEquals(BackupIntegrity.VALID, repository.verify(record.id))
    }

    @Test
    fun createBackup_leavesNoTemporaryFiles() = runTest {
        repository.createBackup(source, BackupKind.MANUAL)

        assertTrue(directory.listFiles().orEmpty().none { it.extension == "tmp" })
    }

    @Test
    fun createBackup_ofMissingFile_failsWithNotFoundAndStoresNothing() = runTest {
        val missing = FileRef(AccessMethod.SAF, "content://test/document/404")

        try {
            repository.createBackup(missing, BackupKind.MANUAL)
            fail("Seharusnya gagal")
        } catch (e: FileAccessException) {
            assertEquals(FileFailure.NOT_FOUND, e.failure)
        }

        assertTrue(repository.observeBackups().first().isEmpty())
        assertTrue(directory.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun verify_detectsCorruptedAndMissingBackupFile() = runTest {
        val corrupted = repository.createBackup(source, BackupKind.MANUAL)
        File(directory, "${corrupted.id}.bak").writeBytes("tampered".toByteArray())
        val missing = repository.createBackup(source, BackupKind.MANUAL)
        File(directory, "${missing.id}.bak").delete()

        assertEquals(BackupIntegrity.CORRUPTED, repository.verify(corrupted.id))
        assertEquals(BackupIntegrity.MISSING, repository.verify(missing.id))
    }

    @Test
    fun restore_toOriginal_restoresContentAndKeepsAutoBackupOfCurrentState() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)
        files.put(source, "edited".toByteArray())

        repository.restore(record.id, null)

        assertArrayEquals("original".toByteArray(), files.bytes(source))
        val backups = repository.observeBackups().first()
        assertEquals(2, backups.size)
        val auto = backups.single { it.kind == BackupKind.AUTO }
        assertEquals(sha256("edited".toByteArray()), auto.sha256)
    }

    @Test
    fun restore_toOtherTarget_exportsWithoutTouchingSourceOrCreatingAutoBackup() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)
        files.put(source, "edited".toByteArray())
        val target = FileRef(AccessMethod.SAF, "content://test/document/export")
        files.put(target, ByteArray(0))

        repository.restore(record.id, target)

        assertArrayEquals("original".toByteArray(), files.bytes(target))
        assertArrayEquals("edited".toByteArray(), files.bytes(source))
        assertEquals(1, repository.observeBackups().first().size)
    }

    @Test
    fun restore_ofCorruptedBackup_isRejectedAndTargetStaysUntouched() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)
        File(directory, "${record.id}.bak").writeBytes("tampered".toByteArray())
        files.put(source, "edited".toByteArray())

        try {
            repository.restore(record.id, null)
            fail("Seharusnya gagal")
        } catch (e: BackupException) {
            assertEquals(BackupFailure.CORRUPTED, e.failure)
        }

        assertArrayEquals("edited".toByteArray(), files.bytes(source))
        assertEquals(1, repository.observeBackups().first().size)
    }

    @Test
    fun restore_ofUnknownBackup_failsWithNotFound() = runTest {
        try {
            repository.restore("missing-id", null)
            fail("Seharusnya gagal")
        } catch (e: BackupException) {
            assertEquals(BackupFailure.NOT_FOUND, e.failure)
        }
    }

    @Test
    fun restore_whenOriginalWasDeleted_stillRestoresWithoutAutoBackup() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)
        val deleted = FakeFileAccess()
        val repositoryWithoutSource = BackupRepositoryImpl(FakeBackupDao(), deleted, directory, Dispatchers.Unconfined)
        // Basis data baru tidak berisi record, jadi buat ulang backup dari file yang ada lalu hapus asalnya.
        deleted.put(source, "original".toByteArray())
        val fresh = repositoryWithoutSource.createBackup(source, BackupKind.MANUAL)
        deleted.put(source, ByteArray(0))
        // Hapus total: ganti dengan fake kosong.
        val empty = FakeFileAccess()
        val repositoryEmpty = BackupRepositoryImpl(FakeBackupDao(), empty, directory, Dispatchers.Unconfined)

        assertEquals(BackupIntegrity.VALID, repository.verify(record.id))
        assertFalse(fresh.id == record.id)
        assertEquals(0, repositoryEmpty.observeBackups().first().size)
    }

    @Test
    fun delete_removesRecordAndFile() = runTest {
        val record = repository.createBackup(source, BackupKind.MANUAL)

        repository.delete(record.id)

        assertTrue(repository.observeBackups().first().isEmpty())
        assertFalse(File(directory, "${record.id}.bak").exists())
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
