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
        return document.copy(root = updateAt(document.root, path.segments, 0) { replacement })
    }

    /** Adds or replaces an object member. [objectPath] must point to an object. */
    fun put(
        document: SaveDocument,
        objectPath: SavePath,
        key: String,
        value: SaveValue,
        replaceExisting: Boolean = false,
    ): SaveDocument {
        val target = read(document, objectPath) as? SaveValue.Object
            ?: throw SaveDocumentException("Target bukan object")
        if (key in target.entries && !replaceExisting) {
            throw SaveDocumentException("Key '$key' sudah ada")
        }
        val updated = target.entries.toMutableMap().apply { put(key, value) }
        return replace(document, objectPath, SaveValue.Object(updated))
    }

    /** Inserts an item at an index from zero through the array size. */
    fun insert(
        document: SaveDocument,
        arrayPath: SavePath,
        index: Int,
        value: SaveValue,
    ): SaveDocument {
        val target = read(document, arrayPath) as? SaveValue.Array
            ?: throw SaveDocumentException("Target bukan array")
        if (index !in 0..target.items.size) {
            throw SaveDocumentException("Indeks sisip $index di luar batas")
        }
        val updated = target.items.toMutableList().apply { add(index, value) }
        return replace(document, arrayPath, SaveValue.Array(updated))
    }

    /** Removes an object member or array item. The root cannot be removed. */
    fun remove(document: SaveDocument, path: SavePath): SaveDocument {
        if (path.segments.isEmpty()) throw SaveDocumentException("Root dokumen tidak dapat dihapus")
        val parentPath = SavePath(path.segments.dropLast(1))
        val last = path.segments.last()
        val parent = read(document, parentPath)
        val updatedParent = when (last) {
            is SavePathSegment.Key -> {
                val obj = parent as? SaveValue.Object
                    ?: throw SaveDocumentException("Parent bukan object")
                if (last.value !in obj.entries) {
                    throw SaveDocumentException("Key '${last.value}' tidak ditemukan")
                }
                SaveValue.Object(obj.entries - last.value)
            }
            is SavePathSegment.Index -> {
                val array = parent as? SaveValue.Array
                    ?: throw SaveDocumentException("Parent bukan array")
                if (last.value !in array.items.indices) {
                    throw SaveDocumentException("Indeks ${last.value} di luar batas")
                }
                SaveValue.Array(array.items.toMutableList().apply { removeAt(last.value) })
            }
        }
        return replace(document, parentPath, updatedParent)
    }

    /** Renames an object key without changing its value or insertion order. */
    fun renameKey(document: SaveDocument, objectPath: SavePath, oldKey: String, newKey: String): SaveDocument {
        val target = read(document, objectPath) as? SaveValue.Object
            ?: throw SaveDocumentException("Target bukan object")
        if (oldKey !in target.entries) throw SaveDocumentException("Key '$oldKey' tidak ditemukan")
        if (oldKey != newKey && newKey in target.entries) {
            throw SaveDocumentException("Key '$newKey' sudah ada")
        }
        val renamed = linkedMapOf<String, SaveValue>()
        target.entries.forEach { (key, value) ->
            renamed[if (key == oldKey) newKey else key] = value
        }
        return replace(document, objectPath, SaveValue.Object(renamed))
    }

    private fun updateAt(
        current: SaveValue,
        segments: List<SavePathSegment>,
        offset: Int,
        transform: (SaveValue) -> SaveValue,
    ): SaveValue {
        val segment = segments[offset]
        val last = offset == segments.lastIndex
        return when (segment) {
            is SavePathSegment.Key -> {
                val obj = current as? SaveValue.Object
                    ?: throw SaveDocumentException("Path meminta object pada key '${segment.value}'")
                val child = obj.entries[segment.value]
                    ?: throw SaveDocumentException("Key '${segment.value}' tidak ditemukan")
                val updated = obj.entries.toMutableMap()
                updated[segment.value] = if (last) transform(child)
                    else updateAt(child, segments, offset + 1, transform)
                SaveValue.Object(updated)
            }
            is SavePathSegment.Index -> {
                val array = current as? SaveValue.Array
                    ?: throw SaveDocumentException("Path meminta array pada indeks ${segment.value}")
                if (segment.value !in array.items.indices) {
                    throw SaveDocumentException("Indeks ${segment.value} di luar batas")
                }
                val updated = array.items.toMutableList()
                updated[segment.value] = if (last) transform(updated[segment.value])
                    else updateAt(updated[segment.value], segments, offset + 1, transform)
                SaveValue.Array(updated)
            }
        }
    }
}
