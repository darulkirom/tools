package com.tools.data.saveeditor

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class UnityNrbfCodecTest {
    @Test fun readsBinaryFormatterStringRootWithoutLoadingClrTypes() {
        val bytes = stream { out ->
            out.writeByte(6) // BinaryObjectString
            out.writeInt(1)
            out.writeByte(5)
            out.write("hello".toByteArray())
            out.writeByte(11)
        }
        val parsed = UnityNrbfCodec.parse(bytes)
        assertEquals(1, parsed.rootId)
        assertEquals(UnityNrbfCodec.Value.Text("hello"), parsed.value)
        assertArrayEquals(bytes, UnityNrbfCodec.serializeUnmodified(parsed))
    }

    @Test fun readsPrimitiveArray() {
        val bytes = stream { out ->
            out.writeByte(15) // ArraySinglePrimitive
            out.writeInt(2) // objectId
            out.writeInt(3)
            out.writeByte(8) // Int32
            out.writeInt(10)
            out.writeInt(20)
            out.writeInt(30)
            out.writeByte(11)
        }
        val parsed = UnityNrbfCodec.parse(bytes)
        assertEquals(UnityNrbfCodec.Value.PrimitiveArray(2, 8, listOf(10, 20, 30)), parsed.value)
    }

    @Test(expected = SaveBinaryFormatException::class)
    fun rejectsUnsupportedObjectGraphInsteadOfExecutingIt() {
        val bytes = stream { out ->
            out.writeByte(3) // ClassWithMembers
            out.writeByte(11)
        }
        UnityNrbfCodec.parse(bytes)
    }


    @Test fun editsAndSerializesPrimitiveArrayWithOriginalObjectId() {
        val bytes = stream { out ->
            out.writeByte(15)
            out.writeInt(42)
            out.writeInt(2)
            out.writeByte(8)
            out.writeInt(5)
            out.writeInt(9)
            out.writeByte(11)
        }
        val parsed = UnityNrbfCodec.parse(bytes)
        val edited = com.tools.domain.saveeditor.SaveValue.Array(
            listOf(
                com.tools.domain.saveeditor.SaveValue.NumberValue("7"),
                com.tools.domain.saveeditor.SaveValue.NumberValue("11"),
            ),
        )
        val encoded = UnityNrbfCodec.serialize(parsed, edited)
        val reopened = UnityNrbfCodec.parse(encoded)
        assertEquals(UnityNrbfCodec.Value.PrimitiveArray(42, 8, listOf(7, 11)), reopened.value)
    }

    private fun stream(records: (DataOutputStream) -> Unit): ByteArray {
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeByte(0) // SerializedStreamHeader
            out.writeInt(1)
            out.writeInt(-1)
            out.writeInt(1)
            out.writeInt(0)
            records(out)
        }
        return bytes.toByteArray()
    }
}