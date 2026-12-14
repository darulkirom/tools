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
    fun searchingItemNameKeepsItsNumericSiblingValuesVisible() {
        val root = SaveValue.Object(
            mapOf(
                "warehouse" to SaveValue.Object(
                    mapOf(
                        "items" to SaveValue.Array(
                            listOf(
                                SaveValue.Object(
                                    mapOf(
                                        "name" to SaveValue.StringValue("Nasi siap makan"),
                                        "quantity" to SaveValue.NumberValue("6"),
                                    ),
                                ),
                                SaveValue.Object(
                                    mapOf(
                                        "name" to SaveValue.StringValue("Air mineral"),
                                        "quantity" to SaveValue.NumberValue("10"),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )
        val fields = flattenSaveFields(root)

        val results = searchSaveFields(fields, "nasi siap makan")

        assertTrue(results.any { it.label == "warehouse.items[0].name" })
        assertTrue(results.any { it.label == "warehouse.items[0].quantity" && it.value == "6" })
        assertFalse(results.any { it.label == "warehouse.items[1].quantity" })
        assertEquals("items[0].quantity", results.single { it.value == "6" }.displayLabel())

        val tree = buildSaveEditorTree(fields)
        val rows = visibleSaveEditorRows(
            tree = tree,
            visiblePaths = results.mapTo(mutableSetOf()) { it.path },
            expandedPaths = emptySet(),
            collapsedPaths = emptySet(),
            searchActive = true,
        )
        assertTrue(rows.any { it.node.field.value == "6" && it.node.field.localLabel() == "quantity" })
    }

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
        assertTrue(fields.any { it.label == "life.field0" && it.section == "life" })
        assertEquals("field0", fields.single { it.label == "life.field0" }.displayLabel())
        assertTrue(fields.any { it.label == "emptyList" && it.type == "Daftar" && !it.editable })
        assertTrue(fields.any { it.label == "emptyObject" && it.type == "Objek" && !it.editable })
        assertFalse(fields.any { it.label == "root" })
    }
}
