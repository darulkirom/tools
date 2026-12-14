package com.tools.domain.saveeditor

enum class SaveFormat { JSON, UNITY_NRBF }

data class SaveDocument(
    val format: SaveFormat,
    val root: SaveValue,
)

sealed interface SaveValue {
    data class Object(val entries: Map<String, SaveValue>) : SaveValue
    data class Array(val items: List<SaveValue>) : SaveValue
    data class StringValue(val value: String) : SaveValue
    /** Keep the numeric lexeme to avoid accidental precision or formatting loss. */
    data class NumberValue(val raw: String) : SaveValue
    data class BooleanValue(val value: Boolean) : SaveValue
    data object NullValue : SaveValue
}

sealed interface SavePathSegment {
    data class Key(val value: String) : SavePathSegment
    data class Index(val value: Int) : SavePathSegment
}

data class SavePath(val segments: List<SavePathSegment>) {
    companion object { val Root = SavePath(emptyList()) }
}

class SaveDocumentException(message: String, cause: Throwable? = null) : Exception(message, cause)
