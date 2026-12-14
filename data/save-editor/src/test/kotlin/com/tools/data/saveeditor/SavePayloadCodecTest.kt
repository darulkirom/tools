package com.tools.data.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import com.tools.domain.saveeditor.SaveDocumentEditor
import com.tools.domain.saveeditor.SavePath
import com.tools.domain.saveeditor.SavePathSegment
import com.tools.domain.saveeditor.SaveValue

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
    fun opensAndPreservesOss2GzipWrappedJsonDat() {
        val source = "\uFEFF" + """{"format":3,"life":"{\"coins\":250,\"nested\":{\"level\":2}}","gameplayCheckpoint":"{\"coins\":240}"}"""
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(source.toByteArray()) }
        }.toByteArray()
        val input = "OSS2".toByteArray(Charsets.US_ASCII) + compressed

        val opened = codec.parse(input, "save.dat")
        val editedDocument = SaveDocumentEditor.replace(
            opened.document,
            SavePath(listOf(SavePathSegment.Key("life"), SavePathSegment.Key("coins"))),
            SaveValue.NumberValue("300"),
        )
        val saved = codec.serialize(opened.copy(document = editedDocument))
        val innerSaved = GZIPInputStream(
            ByteArrayInputStream(saved, 4, saved.size - 4),
        ).use { it.readBytes() }
        val reopened = codec.parse(saved, "save.dat")

        assertEquals("OSS2 + GZIP + JSON", opened.displayFormat)
        assertEquals(true, opened.utf8Bom)
        assertEquals(
            SaveValue.NumberValue("250"),
            SaveDocumentEditor.read(
                opened.document,
                SavePath(listOf(SavePathSegment.Key("life"), SavePathSegment.Key("coins"))),
            ),
        )
        assertEquals(true, innerSaved.copyOfRange(0, 3).contentEquals(byteArrayOf(0xef.toByte(), 0xbb.toByte(), 0xbf.toByte())))
        assertEquals(true, saved.copyOfRange(0, 4).contentEquals("OSS2".toByteArray(Charsets.US_ASCII)))
        assertEquals("OSS2 + GZIP + JSON", reopened.displayFormat)
        assertEquals(
            SaveValue.NumberValue("300"),
            SaveDocumentEditor.read(
                reopened.document,
                SavePath(listOf(SavePathSegment.Key("life"), SavePathSegment.Key("coins"))),
            ),
        )
        assertEquals(
            SaveValue.NumberValue("240"),
            SaveDocumentEditor.read(
                reopened.document,
                SavePath(listOf(SavePathSegment.Key("gameplayCheckpoint"), SavePathSegment.Key("coins"))),
            ),
        )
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
