package com.tools.data.saveeditor

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets

/**
 * Safe, schema-free reader for the .NET Remoting Binary Format (NRBF) used by
 * BinaryFormatter. It never loads assemblies, resolves CLR types, or invokes
 * constructors. The first implementation deliberately supports self-contained
 * primitive/string roots and rejects object graphs it cannot faithfully round-trip.
 */
object UnityNrbfCodec {
    data class Parsed(
        val rootId: Int,
        val value: Value,
        val originalBytes: ByteArray,
    )

    sealed interface Value {
        data class Text(val value: String) : Value
        data class Primitive(val type: Int, val value: Any) : Value
        data class PrimitiveArray(val type: Int, val values: List<Any>) : Value
        data class StringArray(val values: List<String?>) : Value
    }

    private const val SERIALIZED_STREAM_HEADER = 0
    private const val BINARY_OBJECT_STRING = 6
    private const val MEMBER_PRIMITIVE_TYPED = 8
    private const val OBJECT_NULL = 10
    private const val MESSAGE_END = 11
    private const val ARRAY_SINGLE_PRIMITIVE = 15
    private const val ARRAY_SINGLE_OBJECT = 16
    private const val ARRAY_SINGLE_STRING = 17
    private const val MAX_ITEMS = 100_000
    private const val MAX_STRING_BYTES = 2 * 1024 * 1024

    fun parse(bytes: ByteArray): Parsed {
        try {
            val input = DataInputStream(ByteArrayInputStream(bytes))
            requireRecord(input, SERIALIZED_STREAM_HEADER)
            val rootId = input.readInt()
            input.readInt() // headerId
            val major = input.readInt()
            val minor = input.readInt()
            if (major != 1 || minor != 0) fail("Versi header NRBF tidak dikenal: $major.$minor")

            val record = input.readUnsignedByte()
            val value = when (record) {
                BINARY_OBJECT_STRING -> { input.readInt(); Value.Text(readString(input)) }
                MEMBER_PRIMITIVE_TYPED -> readPrimitive(input)
                ARRAY_SINGLE_PRIMITIVE -> readPrimitiveArray(input)
                ARRAY_SINGLE_STRING -> readStringArray(input)
                ARRAY_SINGLE_OBJECT -> readObjectArray(input)
                else -> fail("Record NRBF $record belum didukung; file asli tetap aman dan tidak diubah.")
            }
            val end = input.readUnsignedByte()
            if (end != MESSAGE_END) fail("Record akhir NRBF tidak valid.")
            if (input.available() != 0) fail("Ada record tambahan yang belum didukung; file tidak boleh ditulis ulang.")
            return Parsed(rootId, value, bytes.copyOf())
        } catch (error: SaveBinaryFormatException) {
            throw error
        } catch (error: Exception) {
            throw SaveBinaryFormatException("NRBF rusak atau terpotong: ${error.message ?: "data tidak valid"}.")
        }
    }

    /** Exact-byte export for an unmodified document. Editing requires a supported writer. */
    fun serializeUnmodified(parsed: Parsed): ByteArray = parsed.originalBytes.copyOf()

    private fun readPrimitive(input: DataInputStream): Value.Primitive {
        val type = input.readUnsignedByte()
        return Value.Primitive(type, readPrimitiveValue(input, type))
    }

    private fun readPrimitiveArray(input: DataInputStream): Value.PrimitiveArray {
        input.readInt() // objectId\n        val length = input.readInt()\n        if (length < 0 || length > MAX_ITEMS) fail("Jumlah elemen array NRBF tidak aman.")\n        val type = input.readUnsignedByte()
        val values = List(length) { readPrimitiveValue(input, type) }
        return Value.PrimitiveArray(type, values)
    }

    private fun readStringArray(input: DataInputStream): Value.StringArray {\n        input.readInt() // objectId\n        val length = input.readInt()
        if (length < 0 || length > MAX_ITEMS) fail("Jumlah elemen array NRBF tidak aman.")
        val values = ArrayList<String?>(length)
        var index = 0
        while (index < length) {
            when (input.readUnsignedByte()) {
                BINARY_OBJECT_STRING -> { input.readInt(); values += readString(input) }
                OBJECT_NULL -> values += null
                else -> fail("Elemen array string NRBF menggunakan record yang belum didukung.")
            }
            index++
        }
        return Value.StringArray(values)
    }

    private fun readObjectArray(input: DataInputStream): Value.StringArray {\n        input.readInt() // objectId\n        val length = input.readInt()
        if (length < 0 || length > MAX_ITEMS) fail("Jumlah elemen array NRBF tidak aman.")
        val values = ArrayList<String?>(length)
        repeat(length) {
            when (input.readUnsignedByte()) {
                BINARY_OBJECT_STRING -> values += readString(input)
                OBJECT_NULL -> values += null
                else -> fail("Array object NRBF hanya dapat dibuka bila elemennya string/null.")
            }
        }
        return Value.StringArray(values)
    }

    private fun readPrimitiveValue(input: DataInputStream, type: Int): Any = when (type) {
        1 -> input.readBoolean() // Boolean
        2 -> input.readByte() // Byte
        3 -> input.readChar() // Char
        6 -> input.readDouble()
        7 -> input.readInt()
        8 -> input.readLong()
        9 -> input.readShort()
        10 -> input.readByte() // SByte
        11 -> input.readFloat()
        14 -> input.readUnsignedShort()
        15 -> input.readUnsignedInt()
        16 -> input.readLong().toULong()
        else -> fail("PrimitiveTypeEnum NRBF $type belum didukung.")
    }

    private fun readString(input: DataInputStream): String {
        val length = read7BitEncodedInt(input)
        if (length < 0 || length > MAX_STRING_BYTES || length > input.available()) {
            fail("Panjang string NRBF tidak valid.")
        }
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, StandardCharsets.UTF_8)
    }

    private fun read7BitEncodedInt(input: DataInputStream): Int {
        var result = 0
        var shift = 0
        repeat(5) {
            val byte = input.readUnsignedByte()
            result = result or ((byte and 0x7f) shl shift)
            if ((byte and 0x80) == 0) return result
            shift += 7
        }
        fail("Panjang string NRBF memakai 7-bit integer yang tidak valid.")
    }

    private fun requireRecord(input: DataInputStream, expected: Int) {
        if (input.readUnsignedByte() != expected) fail("Header SerializedStreamHeader NRBF tidak ditemukan.")
    }

    private fun fail(message: String): Nothing = throw SaveBinaryFormatException(message)
}