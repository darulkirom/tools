package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveValue
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets

/**
 * Safe subset reader/writer for .NET NRBF (BinaryFormatter) streams.
 * It never loads CLR assemblies, resolves runtime types, or executes constructors.
 * Unsupported object graphs are rejected before the source file can be changed.
 */
object UnityNrbfCodec {
    data class Parsed(val rootId: Int, val value: Value, val originalBytes: ByteArray)

    sealed interface Value {
        data class Text(val value: String) : Value
        data class Primitive(val type: Int, val value: Any) : Value
        data class PrimitiveArray(val objectId: Int, val type: Int, val values: List<Any>) : Value
        data class StringArray(val objectId: Int, val recordType: Int, val values: List<String?>) : Value
    }

    private const val STREAM_HEADER = 0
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
            if (input.readUnsignedByte() != STREAM_HEADER) fail("Header NRBF tidak ditemukan.")
            val rootId = input.readInt()
            input.readInt() // headerId
            val major = input.readInt()
            val minor = input.readInt()
            if (major != 1 || minor != 0) fail("Versi NRBF tidak dikenal: $major.$minor")
            val record = input.readUnsignedByte()
            val value = when (record) {
                BINARY_OBJECT_STRING -> { input.readInt(); Value.Text(readString(input)) }
                MEMBER_PRIMITIVE_TYPED -> readPrimitive(input)
                ARRAY_SINGLE_PRIMITIVE -> readPrimitiveArray(input)
                ARRAY_SINGLE_STRING -> readStringArray(input, record)
                ARRAY_SINGLE_OBJECT -> readStringArray(input, record)
                else -> fail("Record NRBF $record belum didukung. File asli tidak diubah.")
            }
            if (input.readUnsignedByte() != MESSAGE_END) fail("Record akhir NRBF tidak valid.")
            if (input.available() != 0) fail("Ada record tambahan yang belum didukung. File tidak boleh ditulis ulang.")
            return Parsed(rootId, value, bytes.copyOf())
        } catch (error: SaveBinaryFormatException) {
            throw error
        } catch (error: Exception) {
            throw SaveBinaryFormatException("NRBF rusak atau terpotong: ${error.message ?: "data tidak valid"}.")
        }
    }

    fun serializeUnmodified(parsed: Parsed): ByteArray = parsed.originalBytes.copyOf()

    fun serialize(parsed: Parsed, root: SaveValue): ByteArray {
        val body = ByteArrayOutputStream()
        DataOutputStream(body).use { out ->
            when (val original = parsed.value) {
                is Value.Text -> {
                    val text = (root as? SaveValue.StringValue)?.value ?: fail("Root harus berupa teks.")
                    out.writeByte(BINARY_OBJECT_STRING)
                    out.writeInt(parsed.rootId)
                    writeString(out, text)
                }
                is Value.Primitive -> {
                    out.writeByte(MEMBER_PRIMITIVE_TYPED)
                    out.writeByte(original.type)
                    writePrimitive(out, original.type, root.toPrimitive(original.type))
                }
                is Value.PrimitiveArray -> {
                    val array = root as? SaveValue.Array ?: fail("Root harus berupa array.")
                    if (array.items.size > MAX_ITEMS) fail("Jumlah elemen array melebihi batas.")
                    out.writeByte(ARRAY_SINGLE_PRIMITIVE)
                    out.writeInt(original.objectId)
                    out.writeInt(array.items.size)
                    out.writeByte(original.type)
                    array.items.forEach { writePrimitive(out, original.type, it.toPrimitive(original.type)) }
                }
                is Value.StringArray -> {
                    val array = root as? SaveValue.Array ?: fail("Root harus berupa array.")
                    if (array.items.size > MAX_ITEMS) fail("Jumlah elemen array melebihi batas.")
                    out.writeByte(original.recordType)
                    out.writeInt(original.objectId)
                    out.writeInt(array.items.size)
                    var nextObjectId = maxOf(parsed.rootId + 1, original.objectId + 1, 1)
                    array.items.forEach { item ->
                        when (item) {
                            SaveValue.NullValue -> out.writeByte(OBJECT_NULL)
                            is SaveValue.StringValue -> {
                                out.writeByte(BINARY_OBJECT_STRING)
                                out.writeInt(nextObjectId++)
                                writeString(out, item.value)
                            }
                            else -> fail("Array string hanya menerima teks atau null.")
                        }
                    }
                }
            }
            out.writeByte(MESSAGE_END)
        }
        val stream = ByteArrayOutputStream()
        DataOutputStream(stream).use { out ->
            out.writeByte(STREAM_HEADER)
            out.writeInt(parsed.rootId)
            out.writeInt(-1)
            out.writeInt(1)
            out.writeInt(0)
            out.write(body.toByteArray())
        }
        return stream.toByteArray()
    }

    private fun readPrimitive(input: DataInputStream): Value.Primitive {
        val type = input.readUnsignedByte()
        return Value.Primitive(type, readPrimitiveValue(input, type))
    }

    private fun readPrimitiveArray(input: DataInputStream): Value.PrimitiveArray {
        val objectId = input.readInt()
        val length = readArrayLength(input)
        val type = input.readUnsignedByte()
        return Value.PrimitiveArray(objectId, type, List(length) { readPrimitiveValue(input, type) })
    }

    private fun readStringArray(input: DataInputStream, recordType: Int): Value.StringArray {
        val objectId = input.readInt()
        val length = readArrayLength(input)
        val values = ArrayList<String?>(length)
        repeat(length) {
            when (input.readUnsignedByte()) {
                BINARY_OBJECT_STRING -> {
                    input.readInt() // string objectId
                    values += readString(input)
                }
                OBJECT_NULL -> values += null
                else -> fail("Array NRBF berisi record elemen yang belum didukung.")
            }
        }
        return Value.StringArray(objectId, recordType, values)
    }

    private fun readArrayLength(input: DataInputStream): Int {
        val length = input.readInt()
        if (length < 0 || length > MAX_ITEMS) fail("Jumlah elemen array NRBF tidak aman.")
        return length
    }

    private fun readPrimitiveValue(input: DataInputStream, type: Int): Any = when (type) {
        1 -> input.readBoolean()
        2 -> input.readUnsignedByte()
        3 -> input.readChar()
        6 -> input.readDouble()
        7 -> input.readShort()
        8 -> input.readInt()
        9 -> input.readLong()
        10 -> input.readByte()
        11 -> input.readFloat()
        14 -> input.readUnsignedShort()
        15 -> input.readInt().toUInt()
        16 -> input.readLong().toULong()
        else -> fail("PrimitiveTypeEnum NRBF $type belum didukung.")
    }

    private fun SaveValue.toPrimitive(type: Int): Any = when (type) {
        1 -> (this as? SaveValue.BooleanValue)?.value ?: fail("Nilai harus boolean.")
        2 -> (this as? SaveValue.NumberValue)?.raw?.toUByteOrNull() ?: fail("Nilai byte tidak valid.")
        3 -> (this as? SaveValue.StringValue)?.value?.singleOrNull() ?: fail("Nilai char harus satu karakter.")
        6 -> number().toDoubleOrNull() ?: fail("Nilai double tidak valid.")
        7 -> number().toShortOrNull() ?: fail("Nilai int16 tidak valid.")
        8 -> number().toIntOrNull() ?: fail("Nilai int32 tidak valid.")
        9 -> number().toLongOrNull() ?: fail("Nilai int64 tidak valid.")
        10 -> number().toByteOrNull() ?: fail("Nilai sbyte tidak valid.")
        11 -> number().toFloatOrNull() ?: fail("Nilai float tidak valid.")
        14 -> number().toUShortOrNull() ?: fail("Nilai uint16 tidak valid.")
        15 -> number().toUIntOrNull() ?: fail("Nilai uint32 tidak valid.")
        16 -> number().toULongOrNull() ?: fail("Nilai uint64 tidak valid.")
        else -> fail("PrimitiveTypeEnum NRBF $type belum dapat diedit.")
    }

    private fun SaveValue.number(): String = (this as? SaveValue.NumberValue)?.raw
        ?: fail("Nilai harus berupa angka.")

    private fun writePrimitive(out: DataOutputStream, type: Int, value: Any) {
        when (type) {
            1 -> out.writeBoolean(value as Boolean)
            2 -> out.writeByte((value as UByte).toInt())
            14 -> out.writeShort((value as UShort).toInt())
            3 -> out.writeChar((value as Char).code)
            6 -> out.writeDouble(value as Double)
            7 -> out.writeShort((value as Short).toInt())
            8 -> out.writeInt(value as Int)
            9 -> out.writeLong(value as Long)
            10 -> out.writeByte((value as Byte).toInt())
            11 -> out.writeFloat(value as Float)
            15 -> out.writeInt((value as UInt).toInt())
            16 -> out.writeLong((value as ULong).toLong())
            else -> fail("PrimitiveTypeEnum NRBF $type belum dapat ditulis.")
        }
    }

    private fun readString(input: DataInputStream): String {
        val length = read7BitLength(input)
        if (length < 0 || length > MAX_STRING_BYTES || length > input.available()) fail("Panjang string NRBF tidak valid.")
        val bytes = ByteArray(length)
        input.readFully(bytes)
        return String(bytes, StandardCharsets.UTF_8)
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

    private fun read7BitLength(input: DataInputStream): Int {
        var result = 0
        var shift = 0
        repeat(5) {
            val byte = input.readUnsignedByte()
            result = result or ((byte and 0x7f) shl shift)
            if ((byte and 0x80) == 0) return result
            shift += 7
        }
        fail("Panjang string NRBF tidak valid.")
    }

    private fun Any.toSaveValue(): SaveValue = when (this) {
        is Boolean -> SaveValue.BooleanValue(this)
        is Char -> SaveValue.StringValue(toString())
        is UByte, is UShort, is UInt, is ULong -> SaveValue.NumberValue(toString())
        is Number -> SaveValue.NumberValue(toString())
        else -> fail("Nilai primitive NRBF tidak dapat ditampilkan.")
    }

    private fun fail(message: String): Nothing = throw SaveBinaryFormatException(message)
}
