package com.tools.core.fileaccess

import com.tools.core.common.IoDispatcher
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import com.tools.domain.repository.FileAccessRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class FileAccessRepositoryImpl @Inject constructor(
    private val saf: SafFileSource,
    private val shizuku: ShizukuFileSource,
    @IoDispatcher private val io: CoroutineDispatcher,
) : FileAccessRepository {

    private fun source(ref: FileRef): FileSource = when (ref.method) {
        AccessMethod.SAF -> saf
        AccessMethod.SHIZUKU -> shizuku
    }

    override suspend fun metadata(ref: FileRef): FileMetadata = withContext(io) {
        guarded { source(ref).metadata(ref.location) }
    }

    override suspend fun list(directory: FileRef): List<FileMetadata> = withContext(io) {
        guarded { source(directory).list(directory.location) }
            .sortedWith(
                compareByDescending<FileMetadata> { it.isDirectory }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name },
            )
    }

    override suspend fun readTo(ref: FileRef, output: OutputStream): Long = withContext(io) {
        guarded { source(ref).openInput(ref.location).use { it.copyTo(output) } }
    }

    override suspend fun writeFrom(ref: FileRef, input: InputStream): Long = withContext(io) {
        guarded { source(ref).openOutput(ref.location).use { input.copyTo(it) } }
    }

    override suspend fun copy(from: FileRef, to: FileRef): Long = withContext(io) {
        if (from == to) throw FileAccessException(FileFailure.IO, "Sumber dan tujuan sama")
        guarded {
            source(from).openInput(from.location).use { input ->
                source(to).openOutput(to.location).use { output -> input.copyTo(output) }
            }
        }
    }

    override suspend fun readBytes(ref: FileRef, maxBytes: Long): ByteArray = withContext(io) {
        guarded {
            source(ref).openInput(ref.location).use { input ->
                val buffer = ByteArray(BUFFER_SIZE)
                val result = ByteArrayOutputStream()
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxBytes) {
                        throw FileAccessException(FileFailure.TOO_LARGE, "File melebihi $maxBytes byte")
                    }
                    result.write(buffer, 0, read)
                }
                result.toByteArray()
            }
        }
    }

    override suspend fun writeBytes(ref: FileRef, bytes: ByteArray) {
        withContext(io) {
            guarded { source(ref).openOutput(ref.location).use { it.write(bytes) } }
        }
    }

    override fun persistPermission(ref: FileRef) {
        if (ref.method == AccessMethod.SAF) saf.persist(ref.location)
    }

    override fun releasePermission(ref: FileRef) {
        if (ref.method == AccessMethod.SAF) saf.release(ref.location)
    }

    override suspend fun persistedGrants(): List<FileMetadata> = withContext(io) {
        saf.persistedLocations().mapNotNull { location ->
            try {
                saf.metadata(location)
            } catch (e: FileAccessException) {
                null
            }
        }
    }

    private inline fun <T> guarded(block: () -> T): T =
        try {
            block()
        } catch (e: FileAccessException) {
            throw e
        } catch (e: IOException) {
            val noSpace = e.message.orEmpty().contains("ENOSPC") ||
                e.message.orEmpty().contains("No space left", ignoreCase = true)
            throw FileAccessException(if (noSpace) FileFailure.NO_SPACE else FileFailure.IO, e.message, e)
        }

    private companion object {
        const val BUFFER_SIZE = 16 * 1024
    }
}
