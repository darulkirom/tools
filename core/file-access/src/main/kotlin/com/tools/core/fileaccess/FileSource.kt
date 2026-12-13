package com.tools.core.fileaccess

import com.tools.domain.model.FileMetadata
import java.io.InputStream
import java.io.OutputStream

/** Satu cara akses file. Fungsi bersifat blocking dan harus dipanggil dari dispatcher IO. */
internal interface FileSource {
    suspend fun metadata(location: String): FileMetadata

    suspend fun list(location: String): List<FileMetadata>

    suspend fun openInput(location: String): InputStream

    /** Membuka untuk menulis dan memotong isi lama. */
    suspend fun openOutput(location: String): OutputStream
}
