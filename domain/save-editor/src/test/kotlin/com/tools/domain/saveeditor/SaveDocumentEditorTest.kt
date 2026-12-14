package com.tools.domain.saveeditor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertThrows
import org.junit.Test

class SaveDocumentEditorTest {
    private val document = SaveDocument(
        SaveFormat.JSON,
        SaveValue.Object(
            linkedMapOf("player" to SaveValue.Object(
                linkedMapOf(
                    "level" to SaveValue.NumberValue("12"),
                    "items" to SaveValue.Array(listOf(
                        SaveValue.StringValue("key"),
                        SaveValue.StringValue("potion"),
                    )),
                ),
            )),
        ),
    )

    private val playerPath = SavePath(listOf(SavePathSegment.Key("player")))
    private val itemsPath = SavePath(listOf(SavePathSegment.Key("player"), SavePathSegment.Key("items")))

    @Test fun readsNestedObjectAndArrayValue() {
        val path = SavePath(listOf(SavePathSegment.Key("player"), SavePathSegment.Key("items"), SavePathSegment.Index(1)))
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

    @Test fun putAddsNewObjectMemberWithoutChangingOriginal() {
        val edited = SaveDocumentEditor.put(document, playerPath, "coins", SaveValue.NumberValue("500"))
        assertEquals(SaveValue.NumberValue("500"), SaveDocumentEditor.read(
            edited, SavePath(playerPath.segments + SavePathSegment.Key("coins")),
        ))
        assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.read(document, SavePath(playerPath.segments + SavePathSegment.Key("coins")))
        }
    }

    @Test fun putRejectsDuplicateUnlessExplicitlyReplacing() {
        assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.put(document, playerPath, "level", SaveValue.NumberValue("30"))
        }
        val edited = SaveDocumentEditor.put(
            document, playerPath, "level", SaveValue.NumberValue("30"), replaceExisting = true,
        )
        assertEquals(SaveValue.NumberValue("30"), SaveDocumentEditor.read(
            edited, SavePath(playerPath.segments + SavePathSegment.Key("level")),
        ))
    }

    @Test fun insertsArrayItemAtRequestedIndex() {
        val edited = SaveDocumentEditor.insert(itemsPath, document, 0, SaveValue.StringValue("map"))
        assertEquals(SaveValue.StringValue("map"), SaveDocumentEditor.read(
            edited, SavePath(itemsPath.segments + SavePathSegment.Index(0)),
        ))
    }

    @Test fun removesObjectMemberAndArrayItem() {
        val withNewMember = SaveDocumentEditor.put(document, playerPath, "coins", SaveValue.NumberValue("1"))
        val withoutMember = SaveDocumentEditor.remove(
            withNewMember, SavePath(playerPath.segments + SavePathSegment.Key("coins")),
        )
        assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.read(withoutMember, SavePath(playerPath.segments + SavePathSegment.Key("coins")))
        }
        val withoutItem = SaveDocumentEditor.remove(
            document, SavePath(itemsPath.segments + SavePathSegment.Index(0)),
        )
        assertEquals(SaveValue.StringValue("potion"), SaveDocumentEditor.read(
            withoutItem, SavePath(itemsPath.segments + SavePathSegment.Index(0)),
        ))
    }

    @Test fun renameKeyPreservesValueAndRejectsCollision() {
        val edited = SaveDocumentEditor.renameKey(document, playerPath, "level", "rank")
        assertEquals(SaveValue.NumberValue("12"), SaveDocumentEditor.read(
            edited, SavePath(playerPath.segments + SavePathSegment.Key("rank")),
        ))
        assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.renameKey(document, playerPath, "level", "items")
        }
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
                SavePathSegment.Key("player"), SavePathSegment.Key("items"), SavePathSegment.Index(9),
            )))
        }
        assertEquals("Indeks 9 di luar batas", error.message)
    }

    @Test fun cannotRemoveRoot() {
        assertThrows(SaveDocumentException::class.java) {
            SaveDocumentEditor.remove(document, SavePath.Root)
        }
    }
}
