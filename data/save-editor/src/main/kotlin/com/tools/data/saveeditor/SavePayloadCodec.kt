package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveDocumentException
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * Opens structured save payloads independently of their filename extension.
 *
 * Supported today:
 * - Plain UTF-8 JSON, including JSON files named .dat.
 * - GZIP-compressed UTF-8 JSON, including compressed .dat files.
 *
 * Other binary formats are rejected without modifying the original bytes. A .dat suffix
 * is not a format specification; format-specific adapters must be added when identified.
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
    )

    fun parse(bytes: ByteArray, fileName: String): Opened {
        if (bytes.isEmpty()) throw SaveDocumentException("File kosong.")
        val gzip = bytes.size >= 2 && bytes[0] == 0x1f.toByte() && bytes[1] == 0x8b.toByte()
        val payload = if (gzip) expandGzip(bytes) else bytes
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
                if (gzip) "GZIP + Unity BinaryFormatter" else "Unity BinaryFormatter (.dat)",
                gzip,
                parsed,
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
        val source = payload.toString(Charsets.UTF_8)
        val document = jsonCodec.parse(source)
        val formatLabel = if (gzip) "GZIP + JSON" else if (fileName.substringAfterLast('.', "").equals("dat", true)) {
            "DAT (JSON)"
        } else "JSON"
        return Opened(document, formatLabel, gzip)
    }

    fun serialize(opened: Opened): ByteArray {
        val raw = opened.nrbfParsed?.let { UnityNrbfCodec.serialize(it, opened.document.root) }
            ?: jsonCodec.serialize(opened.document).toByteArray(Charsets.UTF_8)
        return if (!opened.gzipWrapped) raw else {
            val output = ByteArrayOutputStream()
            GZIPOutputStream(output).use { it.write(raw) }
            output.toByteArray()
        }
    }

    private fun Any.toSaveValue(): com.tools.domain.saveeditor.SaveValue = when (this) {
        is Boolean -> com.tools.domain.saveeditor.SaveValue.BooleanValue(this)
        is Char -> com.tools.domain.saveeditor.SaveValue.StringValue(toString())
        is Number -> com.tools.domain.saveeditor.SaveValue.NumberValue(toString())
        is UShort, is UInt, is ULong -> com.tools.domain.saveeditor.SaveValue.NumberValue(toString())
        else -> throw SaveDocumentException("Primitive NRBF tidak dapat ditampilkan.")
    }

    private fun expandGzip(bytes: ByteArray): ByteArray {
        try {
            GZIPInputStream(ByteArrayInputStream(bytes)).use { input ->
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

    companion object {
        const val DEFAULT_MAX_EXPANDED_BYTES = 8 * 1024 * 1024
    }
}
