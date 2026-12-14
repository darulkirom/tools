package com.tools.domain.saveeditor

interface SaveDocumentCodec {
    val format: SaveFormat
    @Throws(SaveDocumentException::class)
    fun parse(source: String): SaveDocument
    @Throws(SaveDocumentException::class)
    fun serialize(document: SaveDocument): String
}
