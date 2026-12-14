package com.tools.domain.saveeditor

/** Immutable path-based edits; the source document remains safe for undo and preview. */
object SaveDocumentEditor {
    fun read(document: SaveDocument, path: SavePath): SaveValue =
        path.segments.fold(document.root) { current, segment ->
            when (segment) {
                is SavePathSegment.Key -> {
                    val obj = current as? SaveValue.Object
                        ?: throw SaveDocumentException("Path meminta object pada key '${segment.value}'")
                    obj.entries[segment.value]
                        ?: throw SaveDocumentException("Key '${segment.value}' tidak ditemukan")
                }
                is SavePathSegment.Index -> {
                    val array = current as? SaveValue.Array
                        ?: throw SaveDocumentException("Path meminta array pada indeks ${segment.value}")
                    array.items.getOrNull(segment.value)
                        ?: throw SaveDocumentException("Indeks ${segment.value} di luar batas")
                }
            }
        }

    fun replace(document: SaveDocument, path: SavePath, replacement: SaveValue): SaveDocument {
        if (path.segments.isEmpty()) return document.copy(root = replacement)
        return document.copy(root = replaceAt(document.root, path.segments, 0, replacement))
    }

    private fun replaceAt(
        current: SaveValue,
        segments: List<SavePathSegment>,
        offset: Int,
        replacement: SaveValue,
    ): SaveValue {
        val segment = segments[offset]
        val last = offset == segments.lastIndex
        return when (segment) {
            is SavePathSegment.Key -> {
                val obj = current as? SaveValue.Object
                    ?: throw SaveDocumentException("Path meminta object pada key '${segment.value}'")
                if (!obj.entries.containsKey(segment.value)) {
                    throw SaveDocumentException("Key '${segment.value}' tidak ditemukan")
                }
                val updated = obj.entries.toMutableMap()
                updated[segment.value] = if (last) replacement else
                    replaceAt(updated.getValue(segment.value), segments, offset + 1, replacement)
                SaveValue.Object(updated)
            }
            is SavePathSegment.Index -> {
                val array = current as? SaveValue.Array
                    ?: throw SaveDocumentException("Path meminta array pada indeks ${segment.value}")
                if (segment.value !in array.items.indices) {
                    throw SaveDocumentException("Indeks ${segment.value} di luar batas")
                }
                val updated = array.items.toMutableList()
                updated[segment.value] = if (last) replacement else
                    replaceAt(updated[segment.value], segments, offset + 1, replacement)
                SaveValue.Array(updated)
            }
        }
    }
}
