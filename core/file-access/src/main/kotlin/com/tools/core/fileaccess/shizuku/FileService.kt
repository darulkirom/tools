package com.tools.core.fileaccess.shizuku

import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import kotlin.system.exitProcess

/**
 * Berjalan di proses Shizuku dengan UID shell, bukan di proses aplikasi.
 * Hanya mengakses apa yang boleh diakses UID shell; tidak ada akses root.
 */
class FileService : IFileService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun list(path: String, offset: Int, limit: Int): Array<String> {
        val directory = existing(path)
        if (!directory.isDirectory) throw IllegalArgumentException("${ShizukuErrors.NOT_DIRECTORY}: $path")
        val children = directory.listFiles()
            ?: throw SecurityException("Tidak bisa membaca isi folder: $path")
        val page = children.sortedBy { it.name }.drop(offset.coerceAtLeast(0)).take(limit.coerceAtLeast(0))
        return Array(page.size) { encode(page[it]) }
    }

    override fun stat(path: String): String = encode(existing(path))

    override fun openRead(path: String): ParcelFileDescriptor {
        val file = existing(path)
        if (file.isDirectory) throw IllegalArgumentException("${ShizukuErrors.IS_DIRECTORY}: $path")
        return open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun openWrite(path: String): ParcelFileDescriptor {
        val file = File(absolute(path))
        if (file.isDirectory) throw IllegalArgumentException("${ShizukuErrors.IS_DIRECTORY}: $path")
        val mode = ParcelFileDescriptor.MODE_WRITE_ONLY or
            ParcelFileDescriptor.MODE_CREATE or
            ParcelFileDescriptor.MODE_TRUNCATE
        return open(file, mode)
    }

    private fun existing(path: String): File {
        val file = File(absolute(path))
        if (!file.exists()) throw IllegalArgumentException("${ShizukuErrors.NOT_FOUND}: $path")
        return file
    }

    private fun absolute(path: String): String {
        require(path.startsWith("/")) { "Path harus absolut: $path" }
        require(path.split('/').none { it == ".." }) { "Path tidak boleh memuat '..': $path" }
        return path
    }

    private fun open(file: File, mode: Int): ParcelFileDescriptor =
        try {
            ParcelFileDescriptor.open(file, mode)
        } catch (e: FileNotFoundException) {
            throw SecurityException(e.message)
        }

    private fun encode(file: File): String =
        ShizukuEntryCodec.encode(
            isDirectory = file.isDirectory,
            size = if (file.isDirectory) -1L else file.length(),
            lastModified = file.lastModified(),
            name = file.name,
        )
}
