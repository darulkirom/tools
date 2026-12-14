package com.tools.features.filetools

import com.tools.domain.saveeditor.SavePath
import com.tools.domain.saveeditor.SavePathSegment
import com.tools.domain.saveeditor.SaveValue

data class SaveEditorField(
    val path: SavePath,
    val label: String,
    val section: String,
    val value: String,
    val type: String,
    val editable: Boolean,
)

internal fun flattenSaveFields(root: SaveValue): List<SaveEditorField> {
    val result = mutableListOf<SaveEditorField>()

    fun visit(
        value: SaveValue,
        path: SavePath,
        label: String,
        section: String,
    ) {
        when (value) {
            is SaveValue.Object -> {
                if (path.segments.isNotEmpty() || value.entries.isEmpty()) {
                    result += SaveEditorField(path, label, section, "${value.entries.size} properti", "Objek", false)
                }
                value.entries.forEach { (key, child) ->
                    val childSection = if (path.segments.isEmpty()) {
                        if (child is SaveValue.Object || child is SaveValue.Array) key else "Umum"
                    } else {
                        section
                    }
                    val childLabel = if (label == "root" || label == section) key else "$label.$key"
                    visit(
                        child,
                        SavePath(path.segments + SavePathSegment.Key(key)),
                        childLabel,
                        childSection,
                    )
                }
            }
            is SaveValue.Array -> {
                result += SaveEditorField(path, label, section, "${value.items.size} item", "Daftar", false)
                value.items.forEachIndexed { index, child ->
                    visit(
                        child,
                        SavePath(path.segments + SavePathSegment.Index(index)),
                        "$label[$index]",
                        section,
                    )
                }
            }
            is SaveValue.StringValue -> result += SaveEditorField(path, label, section, value.value, "Teks", true)
            is SaveValue.NumberValue -> result += SaveEditorField(path, label, section, value.raw, "Angka", true)
            is SaveValue.BooleanValue -> result += SaveEditorField(path, label, section, value.value.toString(), "Boolean", true)
            SaveValue.NullValue -> result += SaveEditorField(path, label, section, "null", "Null", true)
        }
    }

    visit(root, SavePath.Root, "root", "root")
    return result
}
