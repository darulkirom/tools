package com.tools.data.saveeditor

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import com.tools.domain.saveeditor.SaveValue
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
        data class PrimitiveArray(val objectId: Int, val type: Int, val values: List<Any>) : Value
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

    /** Rebuilds supported root records while preserving the NRBF stream header and primitive type. */
    fun serialize(parsed: Parsed, root: SaveValue): ByteArray {
        val body = ByteArrayOutputStream()
        val out = DataOutputStream(body)
        when (val original = parsed.value) {
            is Value.Text -> {
                val text = (root as? SaveValue.StringValue)?.value ?: fail("Root NRBF ini harus berupa teks.")
                out.writeByte(BINARY_OBJECT_STRING)
                out.writeInt(parsed.rootId)
                writeString(out, text)
            }
            is Value.Primitive -> {
                val value = root.asPrimitive(original.type)
                out.writeByte(MEMBER_PRIMITIVE_TYPED)
                out.writeByte(original.type)
                writePrimitiveValue(out, original.type, value)
            }
            is Value.PrimitiveArray -> {
                val array = root as? SaveValue.Array ?: fail("Root NRBF ini harus berupa array.")
                if (array.items.size > MAX_ITEMS) fail("Jumlah elemen array melebihi batas.")
                out.writeByte(ARRAY_SINGLE_PRIMITIVE)
                out.writeInt(original.objectId)
                out.writeInt(array.items.size)
                out.writeByte(original.type)
                array.items.forEach { item -> writePrimitiveValue(out, original.type, item.asPrimitive(original.type)) }
            }
            is Value.StringArray -> fail("Serialisasi ulang array string/object NRBF belum tersedia; file asli tidak diubah.")
        }
        out.writeByte(MESSAGE_END)
        out.flush()
        val stream = ByteArrayOutputStream()
        DataOutputStream(stream).use { header ->
            header.writeByte(SERIALIZED_STREAM_HEADER)
            header.writeInt(parsed.rootId)
            header.writeInt(-1)
            header.writeInt(1)
            header.writeInt(0)
            header.write(body.toByteArray())
        }
        return stream.toByteArray()
    }

    private fun SaveValue.asPrimitive(type: Int): Any = when (type) {
        1 -> (this as? SaveValue.BooleanValue)?.value ?: fail("Nilai harus boolean.")
        2 -> (this as? SaveValue.NumberValue)?.raw?.toUByteOrNull()?.toByte() ?: fail("Nilai byte tidak valid.")
        3 -> (this as? SaveValue.StringValue)?.value?.singleOrNull() ?: fail("Nilai char harus satu karakter.")
        6 -> (this as? SaveValue.NumberValue)?.raw?.toDoubleOrNull() ?: fail("Nilai double tidak valid.")
        7 -> (this as? SaveValue.NumberValue)?.raw?.toIntOrNull() ?: fail("Nilai int32 tidak valid.")
        8 -> (this as? SaveValue.NumberValue)?.raw?.toLongOrNull() ?: fail("Nilai int64 tidak valid.")
        9 -> (this as? SaveValue.NumberValue)?.raw?.toShortOrNull() ?: fail("Nilai int16 tidak valid.")
        10 -> (this as? SaveValue.NumberValue)?.raw?.toByteOrNull() ?: fail("Nilai sbyte tidak valid.")
        11 -> (this as? SaveValue.NumberValue)?.raw?.toFloatOrNull() ?: fail("Nilai float tidak valid.")
        14 -> (this as? SaveValue.NumberValue)?.raw?.toUShortOrNull() ?: fail("Nilai uint16 tidak valid.")
        15 -> (this as? SaveValue.NumberValue)?.raw?.toUIntOrNull() ?: fail("Nilai uint32 tidak valid.")
        16 -> (this as? SaveValue.NumberValue)?.raw?.toULongOrNull() ?: fail("Nilai uint64 tidak valid.")
        else -> fail("Tipe primitive NRBF $type belum dapat diedit.")
    }

    private fun writePrimitiveValue(out: DataOutputStream, type: Int, value: Any) {
        when (type) {
            1 -> out.writeBoolean(value as Boolean)
            2, 10 -> out.writeByte(value as Byte)
            3 -> out.writeChar(value as Char)
            6 -> out.writeDouble(value as Double)
            7 -> out.writeShort(value as Short)
            8 -> out.writeInt(value as Int)
            9 -> out.writeLong(value as Long)
            11 -> out.writeFloat(value as Float)
            14 -> out.writeShort((value as UShort).toInt())
            15 -> out.writeInt((value as UInt).toInt())
            16 -> out.writeLong((value as ULong).toLong())
            else -> fail("Tipe primitive NRBF $type belum dapat ditulis.")
        }
    }

    private fun writeString(out: DataOutputStream, value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        if (bytes.size > MAX_STRING_BYTES) fail("String melebihi batas aman.")
        var length = bytes.size
        while (length >= 0x80) {
            out.writeByte((length and 0x7f) or 0x80)
            length = length ushr 7
        }
        out.writeByte(length)
        out.write(bytes)
    }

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
        7 -> input.readShort()
        8 -> input.readInt()
        9 -> input.readLong()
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