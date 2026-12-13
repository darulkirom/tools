package com.tools.core.fileaccess

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileFailure
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class SafFileSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : FileSource {

    private val resolver: ContentResolver get() = context.contentResolver

    override suspend fun metadata(location: String): FileMetadata {
        val documentUri = toDocumentUri(Uri.parse(location))
        return query(documentUri, DOCUMENT_PROJECTION) { it.toMetadata(documentUri) }.firstOrNull()
            ?: throw FileAccessException(FileFailure.NOT_FOUND, "Dokumen tidak ditemukan")
    }

    override suspend fun list(location: String): List<FileMetadata> {
        val (treeUri, parentId) = treeAndDocumentId(Uri.parse(location))
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
        return query(childrenUri, DOCUMENT_PROJECTION) { cursor ->
            cursor.string(Document.COLUMN_DOCUMENT_ID)?.let { childId ->
                cursor.toMetadata(DocumentsContract.buildDocumentUriUsingTree(treeUri, childId))
            }
        }.filterNotNull()
    }

    override suspend fun openInput(location: String): InputStream =
        try {
            resolver.openInputStream(Uri.parse(location))
                ?: throw FileAccessException(FileFailure.IO, "Provider tidak mengembalikan stream")
        } catch (e: FileNotFoundException) {
            throw FileAccessException(FileFailure.NOT_FOUND, e.message, e)
        } catch (e: SecurityException) {
            throw FileAccessException(FileFailure.PERMISSION_DENIED, e.message, e)
        }

    override suspend fun openOutput(location: String): OutputStream =
        try {
            resolver.openOutputStream(Uri.parse(location), "wt")
                ?: throw FileAccessException(FileFailure.IO, "Provider tidak mengembalikan stream")
        } catch (e: FileNotFoundException) {
            throw FileAccessException(FileFailure.NOT_FOUND, e.message, e)
        } catch (e: SecurityException) {
            throw FileAccessException(FileFailure.PERMISSION_DENIED, e.message, e)
        }

    fun persist(location: String) {
        val uri = grantUriFor(Uri.parse(location))
        val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.takePersistableUriPermission(uri, readWrite)
        } catch (e: SecurityException) {
            // Sebagian provider hanya memberi izin baca.
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (readOnlyFailure: SecurityException) {
                // Izin sementara tetap berlaku selama proses hidup; tidak ada yang bisa disimpan.
            }
        }
    }

    fun release(location: String) {
        val uri = grantUriFor(Uri.parse(location))
        val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            resolver.releasePersistableUriPermission(uri, readWrite)
        } catch (e: SecurityException) {
            // Izin sudah tidak ada.
        }
    }

    fun persistedLocations(): List<String> =
        resolver.persistedUriPermissions.filter { it.isReadPermission }.map { it.uri.toString() }

    private fun <T> query(uri: Uri, projection: Array<String>, map: (Cursor) -> T): List<T> =
        try {
            val cursor = resolver.query(uri, projection, null, null, null)
            if (cursor == null) {
                emptyList()
            } else {
                cursor.use { c -> buildList { while (c.moveToNext()) add(map(c)) } }
            }
        } catch (e: SecurityException) {
            throw FileAccessException(FileFailure.PERMISSION_DENIED, e.message, e)
        } catch (e: IllegalArgumentException) {
            throw FileAccessException(FileFailure.NOT_FOUND, e.message, e)
        }

    private fun Cursor.toMetadata(documentUri: Uri): FileMetadata {
        val mime = string(Document.COLUMN_MIME_TYPE)
        return FileMetadata(
            ref = FileRef(AccessMethod.SAF, documentUri.toString()),
            name = string(Document.COLUMN_DISPLAY_NAME) ?: documentUri.lastPathSegment.orEmpty(),
            sizeBytes = long(Document.COLUMN_SIZE) ?: FileMetadata.UNKNOWN_SIZE,
            lastModified = long(Document.COLUMN_LAST_MODIFIED)?.takeIf { it > 0 },
            mimeType = mime,
            isDirectory = mime == Document.MIME_TYPE_DIR,
        )
    }

    private fun Cursor.string(column: String): String? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getString(index) else null
    }

    private fun Cursor.long(column: String): Long? {
        val index = getColumnIndex(column)
        return if (index >= 0 && !isNull(index)) getLong(index) else null
    }

    private fun toDocumentUri(uri: Uri): Uri =
        if (DocumentsContract.isDocumentUri(context, uri)) {
            uri
        } else {
            try {
                DocumentsContract.buildDocumentUriUsingTree(uri, DocumentsContract.getTreeDocumentId(uri))
            } catch (e: IllegalArgumentException) {
                uri
            }
        }

    private fun treeAndDocumentId(uri: Uri): Pair<Uri, String> =
        try {
            val treeUri = DocumentsContract.buildTreeDocumentUri(
                uri.authority,
                DocumentsContract.getTreeDocumentId(uri),
            )
            val documentId = if (DocumentsContract.isDocumentUri(context, uri)) {
                DocumentsContract.getDocumentId(uri)
            } else {
                DocumentsContract.getTreeDocumentId(uri)
            }
            treeUri to documentId
        } catch (e: IllegalArgumentException) {
            throw FileAccessException(FileFailure.IO, "Lokasi ini bukan folder yang bisa dijelajahi", e)
        }

    /** URI yang benar-benar diberi izin: akar tree untuk dokumen di dalam tree, atau URI itu sendiri. */
    private fun grantUriFor(uri: Uri): Uri =
        if (uri.pathSegments.contains("tree")) {
            try {
                DocumentsContract.buildTreeDocumentUri(uri.authority, DocumentsContract.getTreeDocumentId(uri))
            } catch (e: IllegalArgumentException) {
                uri
            }
        } else {
            uri
        }

    private companion object {
        val DOCUMENT_PROJECTION = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE,
            Document.COLUMN_LAST_MODIFIED,
        )
    }
}
