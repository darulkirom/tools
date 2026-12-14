package com.tools.data.saveeditor

import java.io.ByteArrayOutputStream

/**
 * Schema-less Protocol Buffers wire reader used for binary .dat inspection.
 * It preserves unknown fields and never guesses that arbitrary bytes are text.
 */
data class ProtobufWireField(
    val number: Int,
    val wireType: Int,
    /** Exact value bytes after the tag; includes the length prefix for wire type 2. */
    val encodedValue: ByteArray,
    val varintValue: ULong? = null,
    val lengthDelimitedValue: ByteArray? = null,
) {
    fun displayValue(): String = when (wireType) {
        0 -> varintValue?.toString() ?: "varint"
        1 -> "fixed64: " + encodedValue.joinToString("") { "%02X".format(it) }
        2 -> {
            val payload = lengthDelimitedValue ?: byteArrayOf()
            val decoded = payload.toString(Charsets.UTF_8)
            if (payload.isNotEmpty() && decoded.none { it == '\uFFFD' } &&
                decoded.none { it.isISOControl() && it !in "\\r\\n\\t" }
            ) "text: $decoded" else "bytes: " + payload.joinToString("") { "%02X".format(it) }
        }
        5 -> "fixed32: " + encodedValue.joinToString("") { "%02X".format(it) }
        else -> "unknown"
    }
}

object ProtobufWireCodec {
    private const val MAX_FIELDS = 100_000
    private const val MAX_LENGTH = 8 * 1024 * 1024

    fun parse(bytes: ByteArray): List<ProtobufWireField> {
        val cursor = Cursor(bytes)
        val fields = ArrayList<ProtobufWireField>()
        while (!cursor.exhausted()) {
            if (fields.size >= MAX_FIELDS) throw SaveBinaryFormatException("Jumlah field melebihi batas aman.")
            val tag = cursor.readVarint()
            val wireType = (tag and 7u).toInt()
            val number = (tag shr 3).toLong()
            if (number !in 1..536_870_911) throw SaveBinaryFormatException("Nomor field tidak valid.")
            when (wireType) {
                0 -> {
                    val start = cursor.position
                    val value = cursor.readVarint()
                    fields += ProtobufWireField(number.toInt(), 0, bytes.copyOfRange(start, cursor.position), value)
                }
                1 -> {
                    val start = cursor.position
                    cursor.skip(8)
                    fields += ProtobufWireField(number.toInt(), 1, bytes.copyOfRange(start, cursor.position))
                }
                2 -> {
                    val start = cursor.position
                    val length = cursor.readVarint()
                    if (length > MAX_LENGTH.toULong()) throw SaveBinaryFormatException("Field terlalu besar.")
                    val payloadStart = cursor.position
                    cursor.skip(length.toInt())
                    fields += ProtobufWireField(
                        number.toInt(), 2, bytes.copyOfRange(start, cursor.position),
                        lengthDelimitedValue = bytes.copyOfRange(payloadStart, cursor.position),
                    )
                }
                5 -> {
                    val start = cursor.position
                    cursor.skip(4)
                    fields += ProtobufWireField(number.toInt(), 5, bytes.copyOfRange(start, cursor.position))
                }
                3, 4 -> throw SaveBinaryFormatException("Protobuf group lama belum didukung.")
                else -> throw SaveBinaryFormatException("Wire type tidak valid: $wireType.")
            }
        }
        return fields
    }

    /** Serializes the parsed field list, retaining all fields not explicitly changed. */
    fun serialize(fields: List<ProtobufWireField>): ByteArray {
        val output = ByteArrayOutputStream()
        fields.forEach { field ->
            require(field.number in 1..536_870_911)
            require(field.wireType in setOf(0, 1, 2, 5))
            writeVarint(output, (field.number.toULong() shl 3) or field.wireType.toULong())
            when (field.wireType) {
                0 -> writeVarint(output, field.varintValue ?: throw SaveBinaryFormatException("Nilai varint hilang."))
                1 -> {
                    require(field.encodedValue.size == 8)
                    output.write(field.encodedValue)
                }
                2 -> {
                    val payload = field.lengthDelimitedValue ?: throw SaveBinaryFormatException("Payload bytes hilang.")
                    writeVarint(output, payload.size.toULong())
                    output.write(payload)
                }
                5 -> {
                    require(field.encodedValue.size == 4)
                    output.write(field.encodedValue)
                }
            }
        }
        return output.toByteArray()
    }

    fun replaceVarint(fields: List<ProtobufWireField>, number: Int, value: ULong, occurrence: Int = 0): List<ProtobufWireField> {
        require(occurrence >= 0)
        var found = 0
        var replaced = false
        val result = fields.map { field ->
            if (!replaced && field.number == number && field.wireType == 0 && found++ == occurrence) {
                replaced = true
                field.copy(encodedValue = encodeVarint(value), varintValue = value)
            } else field
        }
        if (!replaced) throw SaveBinaryFormatException("Field $number#$occurrence tidak ditemukan.")
        return result
    }

    fun replaceBytes(fields: List<ProtobufWireField>, number: Int, value: ByteArray, occurrence: Int = 0): List<ProtobufWireField> {
        require(occurrence >= 0)
        var found = 0
        var replaced = false
        val result = fields.map { field ->
            if (!replaced && field.number == number && field.wireType == 2 && found++ == occurrence) {
                replaced = true
                field.copy(encodedValue = encodeVarint(value.size.toULong()) + value, lengthDelimitedValue = value.copyOf())
            } else field
        }
        if (!replaced) throw SaveBinaryFormatException("Field $number#$occurrence tidak ditemukan.")
        return result
    }

    private fun encodeVarint(value: ULong): ByteArray = ByteArrayOutputStream().also { writeVarint(it, value) }.toByteArray()

    private fun writeVarint(output: ByteArrayOutputStream, source: ULong) {
        var value = source
        while (value >= 0x80u) {
            output.write(((value and 0x7fu) or 0x80u).toInt())
            value = value shr 7
        }
        output.write(value.toInt())
    }

    private class Cursor(private val bytes: ByteArray) {
        var position = 0
            private set
        fun exhausted() = position == bytes.size
        fun skip(count: Int) {
            if (count < 0 || count > bytes.size - position) throw SaveBinaryFormatException("Data terpotong atau panjang field tidak valid.")
            position += count
        }
        fun readVarint(): ULong {
            var result = 0uL
            var shift = 0
            repeat(10) {
                if (position >= bytes.size) throw SaveBinaryFormatException("Varint terpotong.")
                val byte = bytes[position++].toInt() and 0xff
                if (shift == 63 && (byte and 0xfe) != 0) throw SaveBinaryFormatException("Varint overflow.")
                result = result or ((byte and 0x7f).toULong() shl shift)
                if ((byte and 0x80) == 0) return result
                shift += 7
            }
            throw SaveBinaryFormatException("Varint terlalu panjang.")
        }
    }

    private fun ByteArray.toHex() = joinToString("") { "%02X".format(it) }
}

class SaveBinaryFormatException(message: String) : Exception(message)
