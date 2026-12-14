package com.tools.data.saveeditor

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ProtobufWireCodecTest {
    @Test fun parsesAndRoundTripsMixedWireTypesLosslessly() {
        // field 1 = varint 150; field 2 = UTF-8 "hi"; field 3 = fixed32.
        val input = byteArrayOf(0x08, 0x96.toByte(), 0x01, 0x12, 0x02, 0x68, 0x69, 0x1d, 0x01, 0x02, 0x03, 0x04)
        val fields = ProtobufWireCodec.parse(input)
        assertEquals(listOf(1, 2, 3), fields.map { it.number })
        assertEquals(150uL, fields[0].varintValue)
        assertEquals("hi", fields[1].lengthDelimitedValue!!.toString(Charsets.UTF_8))
        assertArrayEquals(input, ProtobufWireCodec.serialize(fields))
    }

    @Test fun editsVarintAndPreservesOtherFields() {
        val input = byteArrayOf(0x08, 0x05, 0x12, 0x01, 0x41)
        val parsed = ProtobufWireCodec.parse(input)
        val changed = ProtobufWireCodec.replaceVarint(parsed, number = 1, value = 99uL)
        val result = ProtobufWireCodec.parse(ProtobufWireCodec.serialize(changed))
        assertEquals(99uL, result.first().varintValue)
        assertEquals("A", result[1].lengthDelimitedValue!!.toString(Charsets.UTF_8))
    }

    @Test fun rejectsTruncatedAndInvalidData() {
        assertThrows(SaveBinaryFormatException::class.java) {
            ProtobufWireCodec.parse(byteArrayOf(0x0a, 0x05, 0x41))
        }
        assertThrows(SaveBinaryFormatException::class.java) {
            ProtobufWireCodec.parse(byteArrayOf(0x0f))
        }
    }
}
