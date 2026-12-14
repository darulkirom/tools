package com.tools.features.filetools

import com.tools.data.saveeditor.JsonSaveDocumentCodec
import com.tools.data.saveeditor.SavePayloadCodec
import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveFormat
import com.tools.domain.saveeditor.SaveValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

class SaveEditorFieldsTest {
    @Test
    fun flattenIncludesNestedValuesAndEmptyStructures() {
        val nestedValues = (0 until 96).associate { "field$it" to SaveValue.NumberValue(it.toString()) }
        val nestedJson = JsonSaveDocumentCodec().serialize(
            SaveDocument(SaveFormat.JSON, SaveValue.Object(nestedValues)),
        )
        val outerJson = JsonSaveDocumentCodec().serialize(
            SaveDocument(
                SaveFormat.JSON,
                SaveValue.Object(
                    linkedMapOf(
                        "format" to SaveValue.NumberValue("3"),
                        "life" to SaveValue.StringValue(nestedJson),
                        "gameplayCheckpoint" to SaveValue.StringValue(nestedJson),
                        "emptyList" to SaveValue.Array(emptyList()),
                        "emptyObject" to SaveValue.Object(emptyMap()),
                    ),
                ),
            ),
        )
        val compressed = ByteArrayOutputStream().also { output ->
            GZIPOutputStream(output).use { it.write(outerJson.toByteArray()) }
        }.toByteArray()
        val opened = SavePayloadCodec().parse(
            "OSS2".toByteArray(Charsets.US_ASCII) + compressed,
            "save.dat",
        )

        val fields = flattenSaveFields(opened.document.root)

        assertEquals(197, fields.size)
        assertEquals(193, fields.count { it.editable })
        assertEquals(96, fields.count { it.section == "life" && it.editable })
        assertEquals(96, fields.count { it.section == "gameplayCheckpoint" && it.editable })
        assertEquals("Umum", fields.single { it.label == "format" }.section)
        assertTrue(fields.any { it.label == "field0" && it.section == "life" })
        assertFalse(fields.any { it.label.startsWith("life.") })
        assertTrue(fields.any { it.label == "emptyList" && it.type == "Daftar" && !it.editable })
        assertTrue(fields.any { it.label == "emptyObject" && it.type == "Objek" && !it.editable })
        assertFalse(fields.any { it.label == "root" })
    }
}
