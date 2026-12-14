package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveDocumentException
import com.tools.domain.saveeditor.SaveFormat
import com.tools.domain.saveeditor.SavePath
import com.tools.domain.saveeditor.SavePathSegment
import com.tools.domain.saveeditor.SaveValue
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Opens structured save payloads independently of their filename extension.
 *
 * Supports JSON and a safe, schema-free NRBF subset for BinaryFormatter saves.
 * NRBF support never loads game assemblies or executes serialized types.
 */
class SavePayloadCodec(
    private val jsonCodec: JsonSaveDocumentCodec = JsonSaveDocumentCodec(),
    private val maxExpandedBytes: Int = DEFAULT_MAX_EXPANDED_BYTES,
) {
    data class Opened(
        val document: SaveDocument,
        val displayFormat: String,
        val gzipWrapped: Boolean,
        val nrbfParsed: UnityNrbfCodec.Parsed? = null,
        val containerHeader: ByteArray = byteArrayOf(),
        val embeddedJsonPaths: Set<SavePath> = emptySet(),
        val utf8Bom: Boolean = false,
    )

    fun parse(bytes: ByteArray, fileName: String): Opened {
        if (bytes.isEmpty()) throw SaveDocumentException("File kosong.")
        val containerHeader = if (
            bytes.startsWith(OSS2_HEADER) &&
            bytes.hasGzipSignature(OSS2_HEADER.size)
        ) OSS2_HEADER else byteArrayOf()
        val gzipOffset = containerHeader.size
        val gzip = bytes.hasGzipSignature(gzipOffset)
        val payload = if (gzip) expandGzip(bytes, gzipOffset) else bytes
        val detection = SaveFormatDetector.detect(payload, fileName)
        if (detection.format == DetectedSaveFormat.UNITY_BINARY_FORMATTER) {
            val parsed = UnityNrbfCodec.parse(payload)
            val root = when (val value = parsed.value) {
                is UnityNrbfCodec.Value.Text -> com.tools.domain.saveeditor.SaveValue.StringValue(value.value)
                is UnityNrbfCodec.Value.Primitive -> value.value.toSaveValue()
                is UnityNrbfCodec.Value.PrimitiveArray -> com.tools.domain.saveeditor.SaveValue.Array(value.values.map { it.toSaveValue() })
                is UnityNrbfCodec.Value.StringArray -> com.tools.domain.saveeditor.SaveValue.Array(value.values.map { item ->
                    item?.let { com.tools.domain.saveeditor.SaveValue.StringValue(it) } ?: com.tools.domain.saveeditor.SaveValue.NullValue
                })
            }
            return Opened(
                SaveDocument(com.tools.domain.saveeditor.SaveFormat.UNITY_NRBF, root),
                when {
                    containerHeader.isNotEmpty() -> "OSS2 + GZIP + Unity BinaryFormatter"
                    gzip -> "GZIP + Unity BinaryFormatter"
                    else -> "Unity BinaryFormatter (.dat)"
                },
                gzip,
                parsed,
                containerHeader,
            )
        }
        if (detection.format != DetectedSaveFormat.JSON) {
            val detail = when (detection.format) {
                DetectedSaveFormat.SQLITE -> "SQLite terdeteksi, tetapi editor tabel SQLite belum tersedia."
                DetectedSaveFormat.ZIP -> "Arsip ZIP terdeteksi. Buka/ekstrak isi arsip terlebih dahulu; editor arsip belum tersedia."
                DetectedSaveFormat.XML -> "XML terdeteksi, tetapi codec XML belum tersedia."
                DetectedSaveFormat.INI -> "INI terdeteksi, tetapi codec INI belum tersedia."
                DetectedSaveFormat.YAML -> "YAML terdeteksi, tetapi codec YAML belum tersedia."
                DetectedSaveFormat.UNITY_BINARY_FORMATTER -> ".NET BinaryFormatter terdeteksi. Dekode memerlukan metadata tipe/assembly game."
                DetectedSaveFormat.MESSAGE_PACK_CANDIDATE,
                DetectedSaveFormat.BSON_CANDIDATE,
                DetectedSaveFormat.CBOR_CANDIDATE,
                DetectedSaveFormat.PROTOBUF_CANDIDATE ->
                    "Format biner masih berupa kandidat. Struktur/schema game diperlukan sebelum aman diedit."
                DetectedSaveFormat.UNKNOWN_BINARY -> "Format biner belum dikenali. File asli tidak diubah."
                DetectedSaveFormat.UNKNOWN_TEXT -> "Konten teks bukan JSON yang didukung editor saat ini."
                DetectedSaveFormat.GZIP -> "GZIP terdeteksi, tetapi isi kompresinya bukan format terstruktur yang didukung."
                DetectedSaveFormat.JSON -> error("Handled above")
            }
            throw SaveDocumentException(detail)
        }
        val utf8Bom = payload.startsWith(UTF8_BOM)
        val source = payload.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val parsedDocument = jsonCodec.parse(source)
        val embeddedJsonPaths = mutableSetOf<SavePath>()
        val root = if (containerHeader.isNotEmpty()) {
            parsedDocument.root.expandEmbeddedJson(SavePath.Root, embeddedJsonPaths)
        } else parsedDocument.root
        val document = parsedDocument.copy(root = root)
        val formatLabel = when {
            containerHeader.isNotEmpty() -> "OSS2 + GZIP + JSON"
            gzip -> "GZIP + JSON"
            fileName.substringAfterLast('.', "").equals("dat", true) -> "DAT (JSON)"
            else -> "JSON"
        }
        return Opened(
            document,
            formatLabel,
            gzip,
            containerHeader = containerHeader,
            embeddedJsonPaths = embeddedJsonPaths,
            utf8Bom = utf8Bom,
        )
    }

    fun serialize(opened: Opened): ByteArray {
        val raw = opened.nrbfParsed?.let { UnityNrbfCodec.serialize(it, opened.document.root) } ?: run {
            val root = opened.document.root.collapseEmbeddedJson(SavePath.Root, opened.embeddedJsonPaths)
            val json = jsonCodec.serialize(opened.document.copy(root = root)).toByteArray(Charsets.UTF_8)
            if (opened.utf8Bom) UTF8_BOM + json else json
        }
        return if (!opened.gzipWrapped) raw else {
            val output = ByteArrayOutputStream()
            GZIPOutputStream(output).use { it.write(raw) }
            val compressed = output.toByteArray()
            if (opened.containerHeader.isEmpty()) compressed else {
                ByteArrayOutputStream(opened.containerHeader.size + compressed.size).apply {
                    write(opened.containerHeader)
                    write(compressed)
                }.toByteArray()
            }
        }
    }

    private fun Any.toSaveValue(): com.tools.domain.saveeditor.SaveValue = when (this) {
        is Boolean -> com.tools.domain.saveeditor.SaveValue.BooleanValue(this)
        is Char -> com.tools.domain.saveeditor.SaveValue.StringValue(toString())
        is Number -> com.tools.domain.saveeditor.SaveValue.NumberValue(toString())
        is UShort, is UInt, is ULong -> com.tools.domain.saveeditor.SaveValue.NumberValue(toString())
        else -> throw SaveDocumentException("Primitive NRBF tidak dapat ditampilkan.")
    }

    private fun SaveValue.expandEmbeddedJson(
        path: SavePath,
        embeddedPaths: MutableSet<SavePath>,
    ): SaveValue = when (this) {
        is SaveValue.Object -> SaveValue.Object(entries.mapValues { (key, value) ->
            value.expandEmbeddedJson(
                SavePath(path.segments + SavePathSegment.Key(key)),
                embeddedPaths,
            )
        })
        is SaveValue.Array -> SaveValue.Array(items.mapIndexed { index, value ->
            value.expandEmbeddedJson(
                SavePath(path.segments + SavePathSegment.Index(index)),
                embeddedPaths,
            )
        })
        is SaveValue.StringValue -> {
            val candidate = value.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
            if (candidate.startsWith("{") || candidate.startsWith("[")) {
                val nested = try {
                    jsonCodec.parse(candidate).root
                } catch (_: SaveDocumentException) {
                    null
                }
                if (nested is SaveValue.Object || nested is SaveValue.Array) {
                    embeddedPaths += path
                    nested.expandEmbeddedJson(path, embeddedPaths)
                } else this
            } else this
        }
        else -> this
    }

    private fun SaveValue.collapseEmbeddedJson(path: SavePath, embeddedPaths: Set<SavePath>): SaveValue {
        if (path in embeddedPaths) {
            return SaveValue.StringValue(jsonCodec.serialize(SaveDocument(SaveFormat.JSON, this)))
        }
        return when (this) {
            is SaveValue.Object -> SaveValue.Object(entries.mapValues { (key, value) ->
                value.collapseEmbeddedJson(
                    SavePath(path.segments + SavePathSegment.Key(key)),
                    embeddedPaths,
                )
            })
            is SaveValue.Array -> SaveValue.Array(items.mapIndexed { index, value ->
                value.collapseEmbeddedJson(
                    SavePath(path.segments + SavePathSegment.Index(index)),
                    embeddedPaths,
                )
            })
            else -> this
        }
    }

    private fun expandGzip(bytes: ByteArray, offset: Int): ByteArray {
        try {
            GZIPInputStream(ByteArrayInputStream(bytes, offset, bytes.size - offset)).use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    if (total > maxExpandedBytes) {
                        throw SaveDocumentException("Data setelah dekompresi melebihi batas aman.")
                    }
                    output.write(buffer, 0, read)
                }
                return output.toByteArray()
            }
        } catch (error: SaveDocumentException) {
            throw error
        } catch (error: Exception) {
            throw SaveDocumentException("GZIP rusak atau tidak dapat dibaca.", error)
        }
    }

    private fun ByteArray.hasGzipSignature(offset: Int): Boolean =
        size >= offset + 2 && this[offset] == 0x1f.toByte() && this[offset + 1] == 0x8b.toByte()

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    companion object {
        const val DEFAULT_MAX_EXPANDED_BYTES = 8 * 1024 * 1024
        private val OSS2_HEADER = "OSS2".toByteArray(Charsets.US_ASCII)
        private val UTF8_BOM = byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte())
    }
}
