package com.tools.domain.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertThrows
import org.junit.Test

class SaveDocumentEditorTest {
    private val document = SaveDocument(
        SaveFormat.JSON,
        SaveValue.Object(
            mapOf("player" to SaveValue.Object(
                mapOf(
                    "level" to SaveValue.NumberValue("12"),
                    "items" to SaveValue.Array(listOf(
                        SaveValue.StringValue("key"),
                        SaveValue.StringValue("potion"),
                    )),
                ),
            )),
        ),
    )

    @Test fun readsNestedObjectAndArrayValue() {
        val path = SavePath(listOf(
            SavePathSegment.Key("player"),
            SavePathSegment.Key("items"),
            SavePathSegment.Index(1),
        ))
        assertEquals(SaveValue.StringValue("potion"), SaveDocumentEditor.read(document, path))
    }

    @Test fun replacementDoesNotMutateOriginalDocument() {
        val path = SavePath(listOf(SavePathSegment.Key("player"), SavePathSegment.Key("level")))
        val edited = SaveDocumentEditor.replace(document, path, SaveValue.NumberValue("99"))
        assertEquals(SaveValue.NumberValue("12"), SaveDocumentEditor.read(document, path))
        assertEquals(SaveValue.NumberValue("99"), SaveDocumentEditor.read(edited, path))
        assertNotSame(document, edited)
    }

    @Test fun canReplaceRootValue() {
        val edited = SaveDocumentEditor.replace(document, SavePath.Root, SaveValue.StringValue("root"))
        assertEquals(SaveValue.StringValue("root"), edited.root)
    }

    @Test fun missingKeyThrows() {
        val error = assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.read(document, SavePath(listOf(SavePathSegment.Key("missing"))))
        }
        assertEquals("Key 'missing' tidak ditemukan", error.message)
    }

    @Test fun invalidArrayIndexThrows() {
        val error = assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.read(document, SavePath(listOf(
                SavePathSegment.Key("player"),
                SavePathSegment.Key("items"),
                SavePathSegment.Index(9),
            )))
        }
        assertEquals("Indeks 9 di luar batas", error.message)
    }
}
