package com.tools.core.designsystem

import androidx.annotation.StringRes

/** Jenis file yang dikenali untuk ditampilkan ke pengguna (menggantikan MIME type mentah). */
enum class FileKind {
    FOLDER,
    AUDIO,
    IMAGE,
    VIDEO,
    JSON,
    XML,
    TEXT,
    DATABASE,
    ARCHIVE,
    DATA,
    OTHER,
}

/** Ekstensi huruf kecil tanpa titik, atau string kosong bila tidak ada. */
fun fileExtension(name: String): String = name.substringAfterLast('.', "").lowercase()

fun fileKindOf(name: String, mimeType: String?, isDirectory: Boolean): FileKind {
    if (isDirectory) return FileKind.FOLDER
    kindForExtension(fileExtension(name))?.let { return it }
    val mime = mimeType.orEmpty()
    return when {
        mime.startsWith("audio/") -> FileKind.AUDIO
        mime.startsWith("image/") -> FileKind.IMAGE
        mime.startsWith("video/") -> FileKind.VIDEO
        mime == "application/json" -> FileKind.JSON
        mime.endsWith("/xml") || mime.endsWith("+xml") -> FileKind.XML
        mime.startsWith("text/") -> FileKind.TEXT
        else -> FileKind.OTHER
    }
}

private fun kindForExtension(extension: String): FileKind? = when (extension) {
    "mp3", "wav", "ogg", "m4a", "aac", "flac", "opus" -> FileKind.AUDIO
    "png", "jpg", "jpeg", "gif", "webp", "bmp" -> FileKind.IMAGE
    "mp4", "mkv", "webm", "3gp" -> FileKind.VIDEO
    "json" -> FileKind.JSON
    "xml" -> FileKind.XML
    "txt", "log", "ini", "cfg", "conf", "md", "csv" -> FileKind.TEXT
    "db", "sqlite", "sqlite3" -> FileKind.DATABASE
    "zip", "rar", "7z", "tar", "gz" -> FileKind.ARCHIVE
    "dat", "bin", "sav", "save", "bak" -> FileKind.DATA
    else -> null
}

@StringRes
fun FileKind.labelRes(): Int = when (this) {
    FileKind.FOLDER -> R.string.file_kind_folder
    FileKind.AUDIO -> R.string.file_kind_audio
    FileKind.IMAGE -> R.string.file_kind_image
    FileKind.VIDEO -> R.string.file_kind_video
    FileKind.JSON -> R.string.file_kind_json
    FileKind.XML -> R.string.file_kind_xml
    FileKind.TEXT -> R.string.file_kind_text
    FileKind.DATABASE -> R.string.file_kind_database
    FileKind.ARCHIVE -> R.string.file_kind_archive
    FileKind.DATA -> R.string.file_kind_data
    FileKind.OTHER -> R.string.file_kind_other
}
