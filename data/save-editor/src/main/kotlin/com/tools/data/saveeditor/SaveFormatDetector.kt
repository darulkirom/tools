package com.tools.data.saveeditor

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

/**
 * Conservative content-based detection. Detection does not imply that a matching decoder exists.
 * Ambiguous binary formats remain candidates and must never be rewritten without a verified codec.
 */
enum class DetectedSaveFormat {
    JSON, XML, SQLITE, ZIP, GZIP, INI, YAML, UNITY_BINARY_FORMATTER,
    MESSAGE_PACK_CANDIDATE, BSON_CANDIDATE, CBOR_CANDIDATE, PROTOBUF_CANDIDATE,
    UNKNOWN_BINARY, UNKNOWN_TEXT,
}

enum class DetectionConfidence { HIGH, MEDIUM, LOW }

data class SaveFormatDetection(
    val format: DetectedSaveFormat,
    val confidence: DetectionConfidence,
    val reason: String,
    val requiresSchema: Boolean = false,
)

object SaveFormatDetector {
    fun detect(bytes: ByteArray, fileName: String = ""): SaveFormatDetection {
        if (bytes.isEmpty()) {
            return SaveFormatDetection(DetectedSaveFormat.UNKNOWN_BINARY, DetectionConfidence.LOW, "File kosong.")
        }
        if (bytes.startsWith(SQLITE_HEADER)) return result(DetectedSaveFormat.SQLITE, DetectionConfidence.HIGH, "Signature SQLite 3 ditemukan.")
        if (bytes.startsWith(ZIP_HEADER)) return result(DetectedSaveFormat.ZIP, DetectionConfidence.HIGH, "Signature ZIP ditemukan.")
        if (bytes.startsWith(GZIP_HEADER)) return result(DetectedSaveFormat.GZIP, DetectionConfidence.HIGH, "Signature GZIP ditemukan.")
        if (bytes.startsWith(UNITY_BINARY_FORMATTER_HEADER)) {
            return SaveFormatDetection(
                DetectedSaveFormat.UNITY_BINARY_FORMATTER,
                DetectionConfidence.HIGH,
                "Header .NET BinaryFormatter terdeteksi; tipe dan assembly game tetap perlu dianalisis.",
                requiresSchema = true,
            )
        }

        val text = bytes.decodeTextOrNull() ?: return detectAmbiguousBinary(fileName)
        val trimmed = text.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (trimmed.isEmpty()) return result(DetectedSaveFormat.UNKNOWN_TEXT, DetectionConfidence.LOW, "Tidak ada konten teks.")
        if (looksLikeJson(trimmed)) return result(DetectedSaveFormat.JSON, DetectionConfidence.HIGH, "Struktur awal sesuai sintaks JSON.")
        if (trimmed.startsWith("<?xml", ignoreCase = true) || XML_ROOT.containsMatchIn(trimmed)) {
            return result(DetectedSaveFormat.XML, DetectionConfidence.HIGH, "Deklarasi atau elemen XML ditemukan.")
        }
        // INI sections/key-value take priority over YAML's broad key:value heuristic.
        if (looksLikeIni(trimmed)) return result(DetectedSaveFormat.INI, DetectionConfidence.MEDIUM, "Section dan pasangan key=value INI ditemukan.")
        if (looksLikeYaml(trimmed)) return result(DetectedSaveFormat.YAML, DetectionConfidence.MEDIUM, "Pola key/value atau document marker YAML ditemukan.")
        return result(DetectedSaveFormat.UNKNOWN_TEXT, DetectionConfidence.LOW, "Konten teks dikenali, tetapi formatnya belum teridentifikasi.")
    }

    private fun detectAmbiguousBinary(fileName: String): SaveFormatDetection {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val candidate = when (ext) {
            "msgpack", "mpk" -> DetectedSaveFormat.MESSAGE_PACK_CANDIDATE
            "bson" -> DetectedSaveFormat.BSON_CANDIDATE
            "cbor" -> DetectedSaveFormat.CBOR_CANDIDATE
            "pb", "protobuf", "dat" -> DetectedSaveFormat.PROTOBUF_CANDIDATE
            else -> DetectedSaveFormat.UNKNOWN_BINARY
        }
        val reason = if (candidate == DetectedSaveFormat.UNKNOWN_BINARY) {
            "Data biner tanpa signature yang dikenali."
        } else {
            "Ekstensi .$ext hanya petunjuk; encoding belum dapat dipastikan dari byte yang tersedia."
        }
        return SaveFormatDetection(candidate, DetectionConfidence.LOW, reason, requiresSchema = true)
    }

    private fun looksLikeJson(value: String): Boolean {
        if (value.startsWith("{")) return true
        if (value.startsWith("[")) {
            val firstArrayValue = value.drop(1).trimStart().firstOrNull()
            if (firstArrayValue in setOf(']', '{', '[', '"', '-', 't', 'f', 'n') ||
                firstArrayValue?.isDigit() == true
            ) return true
        }
        return value == "null" || value == "true" || value == "false" ||
            value.firstOrNull()?.let { it == '"' || it == '-' || it.isDigit() } == true
    }

    private fun looksLikeYaml(value: String): Boolean =
        value.startsWith("---") || YAML_KEY.containsMatchIn(value)

    private fun looksLikeIni(value: String): Boolean {
        val lines = value.lineSequence().map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith(";") }
            .toList()
        return lines.any { it.startsWith("[") && it.endsWith("]") } ||
            lines.any { '=' in it && !it.startsWith("{") }
    }

    private fun ByteArray.decodeTextOrNull(): String? {
        if (any { byte -> byte == 0.toByte() }) return null
        val decoded = toString(StandardCharsets.UTF_8)
        if (decoded.any { char -> char.isISOControl() && char !in "\r\n\t" }) return null
        val replacementCount = decoded.count { it == '\uFFFD' }
        if (replacementCount > maxOf(1, decoded.length / 50)) return null
        return decoded
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
        size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }

    private fun result(format: DetectedSaveFormat, confidence: DetectionConfidence, reason: String) =
        SaveFormatDetection(format, confidence, reason)

    private val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charset.forName("US-ASCII"))
    private val ZIP_HEADER = byteArrayOf(0x50, 0x4B, 0x03, 0x04)
    private val GZIP_HEADER = byteArrayOf(0x1F, 0x8B.toByte())
    private val UNITY_BINARY_FORMATTER_HEADER = byteArrayOf(
        0x00, 0x01, 0x00, 0x00, 0x00, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte(),
    )
    private val XML_ROOT = Regex("^<([A-Za-z_:][A-Za-z0-9_.:-]*)(\\s|>|/)")
    private val YAML_KEY = Regex("^[A-Za-z_][A-Za-z0-9_.-]*\\s*:")
}
