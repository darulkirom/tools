package com.tools.domain.repository

import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import java.io.InputStream
import java.io.OutputStream

/**
 * Akses file lewat SAF atau Shizuku. Semua fungsi melempar
 * [com.tools.domain.model.FileAccessException] bila gagal.
 */
interface FileAccessRepository {
    suspend fun metadata(ref: FileRef): FileMetadata

    /** Isi folder, folder lebih dulu lalu urut nama. */
    suspend fun list(directory: FileRef): List<FileMetadata>

    /** Menyalin isi file ke [output] tanpa memuat seluruhnya ke memori. Mengembalikan jumlah byte. */
    suspend fun readTo(ref: FileRef, output: OutputStream): Long

    /** Menimpa isi file dengan [input]. Mengembalikan jumlah byte. */
    suspend fun writeFrom(ref: FileRef, input: InputStream): Long

    suspend fun copy(from: FileRef, to: FileRef): Long

    suspend fun readBytes(ref: FileRef, maxBytes: Long): ByteArray

    suspend fun writeBytes(ref: FileRef, bytes: ByteArray)

    /** Menyimpan izin SAF agar tetap berlaku setelah aplikasi ditutup. Diabaikan untuk Shizuku. */
    fun persistPermission(ref: FileRef)

    fun releasePermission(ref: FileRef)

    /** File dan folder SAF yang izinnya tersimpan dan masih bisa dibaca. */
    suspend fun persistedGrants(): List<FileMetadata>
}
