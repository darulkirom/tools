package com.tools.core.fileaccess.shizuku

/** Pesan error yang dilempar FileService dan dipetakan kembali di sisi aplikasi. */
internal object ShizukuErrors {
    const val NOT_FOUND = "NOT_FOUND"
    const val NOT_DIRECTORY = "NOT_DIRECTORY"
    const val IS_DIRECTORY = "IS_DIRECTORY"
}

/** Format satu baris: jenis, ukuran, waktu ubah, nama, dipisah karakter unit separator (U+001F). */
internal object ShizukuEntryCodec {
    private const val SEPARATOR = '\u001F'
    private const val DIRECTORY = "D"
    private const val FILE = "F"

    data class Entry(
        val isDirectory: Boolean,
        val size: Long,
        val lastModified: Long,
        val name: String,
    )

    fun encode(isDirectory: Boolean, size: Long, lastModified: Long, name: String): String =
        listOf(if (isDirectory) DIRECTORY else FILE, size, lastModified, name).joinToString(SEPARATOR.toString())

    fun decode(line: String): Entry? {
        val parts = line.split(SEPARATOR, limit = 4)
        if (parts.size != 4) return null
        val kind = parts[0]
        if (kind != DIRECTORY && kind != FILE) return null
        val size = parts[1].toLongOrNull() ?: return null
        val modified = parts[2].toLongOrNull() ?: return null
        return Entry(isDirectory = kind == DIRECTORY, size = size, lastModified = modified, name = parts[3])
    }
}
