package com.tools.data.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveFormat
import com.tools.domain.saveeditor.SaveValue
import java.util.zip.GZIPOutputStream

class SavePayloadCodecTest {
    private val codec = SavePayloadCodec()

    @Test
    fun opensJsonContentWithDatExtensionAndRoundTrips() {
        val opened = codec.parse("""{"player":{"coins":120},"level":4}""".toByteArray(), "profile.dat")

        assertEquals("DAT (JSON)", opened.displayFormat)
        assertEquals(false, opened.gzipWrapped)
        assertEquals("""{
    "player": {
        "coins": 120
    },
    "level": 4
}""", codec.serialize(opened).toString(Charsets.UTF_8))
    }

    @Test
    fun opensAndPreservesGzipWrappedJsonDat() {
        val source = """{"coins":250}"""
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(source.toByteArray()) }

        val opened = codec.parse(output.toByteArray(), "save.dat")
        val saved = codec.serialize(opened)
        val reopened = codec.parse(saved, "save.dat")

        assertEquals("GZIP + JSON", opened.displayFormat)
        assertEquals(true, reopened.gzipWrapped)
        assertEquals("GZIP + JSON", reopened.displayFormat)
    }

    @Test
    fun rejectsUnknownBinaryDatWithoutAttemptingToRewriteIt() {
        val error = assertThrows(Exception::class.java) {
            codec.parse(byteArrayOf(0x00, 0x7f, 0x01, 0x02), "save.dat")
        }
        assertEquals(true, error.message!!.contains("Format biner"))
    }

    @Test
    fun rejectsGzipExpansionAboveLimit() {
        val source = ByteArray(2048) { 65 }
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(source) }
        val limited = SavePayloadCodec(maxExpandedBytes = 128)

        assertThrows(Exception::class.java) { limited.parse(output.toByteArray(), "save.dat") }
    }
}
