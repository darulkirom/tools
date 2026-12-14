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
            out.writeByte(7) // Int32
            out.writeInt(10)
            out.writeInt(20)
            out.writeInt(30)
            out.writeByte(11)
        }
        val parsed = UnityNrbfCodec.parse(bytes)
        assertEquals(UnityNrbfCodec.Value.PrimitiveArray(7, listOf(10, 20, 30)), parsed.value)
    }

    @Test(expected = SaveBinaryFormatException::class)
    fun rejectsUnsupportedObjectGraphInsteadOfExecutingIt() {
        val bytes = stream { out ->
            out.writeByte(3) // ClassWithMembers
            out.writeByte(11)
        }
        UnityNrbfCodec.parse(bytes)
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