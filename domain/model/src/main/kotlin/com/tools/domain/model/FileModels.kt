package com.tools.domain.model

enum class AccessMethod {
    SAF,
    SHIZUKU,
}

/**
 * Referensi ke sebuah file atau folder.
 * [location] berisi URI content untuk [AccessMethod.SAF] dan path absolut untuk [AccessMethod.SHIZUKU].
 */
data class FileRef(
    val method: AccessMethod,
    val location: String,
)

data class FileMetadata(
    val ref: FileRef,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long?,
    val mimeType: String?,
    val isDirectory: Boolean,
) {
    companion object {
        const val UNKNOWN_SIZE = -1L
    }
}

enum class FileFailure {
    NOT_FOUND,
    PERMISSION_DENIED,
    SHIZUKU_UNAVAILABLE,
    TOO_LARGE,
    NO_SPACE,
    IO,
}

/** Kegagalan operasi file yang sudah diklasifikasikan sehingga UI bisa menampilkan pesan yang tepat. */
class FileAccessException(
    val failure: FileFailure,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message ?: failure.name, cause)
