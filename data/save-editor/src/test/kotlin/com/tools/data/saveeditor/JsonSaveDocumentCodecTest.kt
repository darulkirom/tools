package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveDocumentEditor
import com.tools.domain.saveeditor.SaveDocumentException
import com.tools.domain.saveeditor.SaveFormat
import com.tools.domain.saveeditor.SavePath
import com.tools.domain.saveeditor.SavePathSegment
import com.tools.domain.saveeditor.SaveValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class JsonSaveDocumentCodecTest {
    private val codec = JsonSaveDocumentCodec()

    @Test fun parsesNestedJsonAndPreservesValueTypes() {
        val document = codec.parse(
            """{"player":{"name":"Rin","level":42,"active":true,"note":null},"inventory":["key",2]}""",
        )
        assertEquals(SaveFormat.JSON, document.format)
        assertEquals(
            SaveValue.StringValue("Rin"),
            SaveDocumentEditor.read(document, SavePath(listOf(
                SavePathSegment.Key("player"), SavePathSegment.Key("name"),
            ))),
        )
        assertEquals(
            SaveValue.NumberValue("42"),
            SaveDocumentEditor.read(document, SavePath(listOf(
                SavePathSegment.Key("player"), SavePathSegment.Key("level"),
            ))),
        )
        assertEquals(
            SaveValue.BooleanValue(true),
            SaveDocumentEditor.read(document, SavePath(listOf(
                SavePathSegment.Key("player"), SavePathSegment.Key("active"),
            ))),
        )
        assertEquals(
            SaveValue.NullValue,
            SaveDocumentEditor.read(document, SavePath(listOf(
                SavePathSegment.Key("player"), SavePathSegment.Key("note"),
            ))),
        )
    }

    @Test fun serializesEditedDocumentAsValidJson() {
        val original = codec.parse("""{"coins":125,"name":"A"}""")
        val edited = SaveDocumentEditor.replace(
            original,
            SavePath(listOf(SavePathSegment.Key("coins"))),
            SaveValue.NumberValue("999999"),
        )
        val reparsed = codec.parse(codec.serialize(edited))
        assertEquals(
            SaveValue.NumberValue("999999"),
            SaveDocumentEditor.read(reparsed, SavePath(listOf(SavePathSegment.Key("coins")))),
        )
        assertEquals(
            SaveValue.StringValue("A"),
            SaveDocumentEditor.read(reparsed, SavePath(listOf(SavePathSegment.Key("name")))),
        )
    }

    @Test fun malformedJsonReturnsDomainError() {
        val error = assertThrows(SaveDocumentException::class.java) {
            codec.parse("""{"coins":""")
        }
        assertEquals(true, error.message.orEmpty().startsWith("JSON tidak valid"))
    }

    @Test fun invalidNumericValueCannotBeSerialized() {
        val document = codec.parse("""{"coins":1}""")
        val edited = SaveDocumentEditor.replace(
            document,
            SavePath(listOf(SavePathSegment.Key("coins"))),
            SaveValue.NumberValue("not-a-number"),
        )
        assertThrows(SaveDocumentException::class.java) { codec.serialize(edited) }
    }
}
