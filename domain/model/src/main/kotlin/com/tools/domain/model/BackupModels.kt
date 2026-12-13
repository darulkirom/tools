package com.tools.domain.model

enum class BackupKind {
    /** Dibuat otomatis sebelum file diubah atau dipulihkan. */
    AUTO,
    MANUAL,
}

data class BackupRecord(
    val id: String,
    val originalName: String,
    val source: FileRef,
    val createdAt: Long,
    val sizeBytes: Long,
    val sha256: String,
    val kind: BackupKind,
)

enum class BackupIntegrity {
    VALID,
    CORRUPTED,
    MISSING,
}

enum class BackupFailure {
    NOT_FOUND,
    CORRUPTED,
    WRITE_VERIFICATION_FAILED,
}

class BackupException(
    val failure: BackupFailure,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message ?: failure.name, cause)
