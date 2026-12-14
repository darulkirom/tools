package com.tools.data.saveeditor

import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveDocumentCodec
import com.tools.domain.saveeditor.SaveDocumentException
import com.tools.domain.saveeditor.SaveFormat
import com.tools.domain.saveeditor.SaveValue
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

class JsonSaveDocumentCodec(
    private val json: Json = Json {
        prettyPrint = true
        isLenient = false
        ignoreUnknownKeys = false
    },
) : SaveDocumentCodec {
    override val format: SaveFormat = SaveFormat.JSON

    override fun parse(source: String): SaveDocument {
        try {
            return SaveDocument(format, json.parseToJsonElement(source).toSaveValue())
        } catch (error: SaveDocumentException) {
            throw error
        } catch (error: Exception) {
            throw SaveDocumentException(
                "JSON tidak valid: ${error.message ?: "format tidak dikenal"}",
                error,
            )
        }
    }

    override fun serialize(document: SaveDocument): String {
        if (document.format != format) {
            throw SaveDocumentException("Codec JSON tidak dapat menulis format ${document.format}")
        }
        return try {
            json.encodeToString(JsonElement.serializer(), document.root.toJsonElement())
        } catch (error: SaveDocumentException) {
            throw error
        } catch (error: Exception) {
            throw SaveDocumentException("Dokumen gagal ditulis sebagai JSON", error)
        }
    }

    private fun JsonElement.toSaveValue(): SaveValue = when (this) {
        is JsonObject -> SaveValue.Object(entries.associate { entry -> entry.key to entry.value.toSaveValue() })
        is JsonArray -> SaveValue.Array(map { it.toSaveValue() })
        JsonNull -> SaveValue.NullValue
        is JsonPrimitive -> when {
            isString -> SaveValue.StringValue(content)
            booleanOrNull != null -> SaveValue.BooleanValue(booleanOrNull!!)
            else -> SaveValue.NumberValue(content)
        }
    }

    private fun SaveValue.toJsonElement(): JsonElement = when (this) {
        is SaveValue.Object -> JsonObject(entries.mapValues { (_, value) -> value.toJsonElement() })
        is SaveValue.Array -> JsonArray(items.map { it.toJsonElement() })
        is SaveValue.StringValue -> JsonPrimitive(value)
        is SaveValue.NumberValue -> {
            if (!JSON_NUMBER.matches(raw)) {
                throw SaveDocumentException("Nilai angka tidak valid: $raw")
            }
            val primitive = json.parseToJsonElement(raw) as? JsonPrimitive
            if (primitive == null || primitive.isString || primitive.booleanOrNull != null) {
                throw SaveDocumentException("Nilai angka tidak valid: $raw")
            }
            primitive
        }
        is SaveValue.BooleanValue -> JsonPrimitive(value)
        SaveValue.NullValue -> JsonNull
    }

    private companion object {
        val JSON_NUMBER = Regex("""-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?""")
    }
}
