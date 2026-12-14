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

data class SaveEditorTreeNode(
    val field: SaveEditorField,
    val children: List<SaveEditorTreeNode>,
) {
    val isContainer: Boolean
        get() = this.field.type == "Objek" || this.field.type == "Daftar"
}

data class VisibleSaveEditorRow(
    val node: SaveEditorTreeNode,
    val depth: Int,
    val expanded: Boolean,
    val editableDescendantCount: Int,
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
                    val childLabel = if (label == "root") key else "$label.$key"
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

internal fun buildSaveEditorTree(fields: List<SaveEditorField>): List<SaveEditorTreeNode> {
    val fieldsByParent = fields.groupBy { field ->
        SavePath(field.path.segments.dropLast(1))
    }

    fun childrenOf(parent: SavePath): List<SaveEditorTreeNode> =
        fieldsByParent[parent].orEmpty().map { field ->
            SaveEditorTreeNode(field, childrenOf(field.path))
        }

    return childrenOf(SavePath.Root)
}

internal fun searchSaveFields(
    fields: List<SaveEditorField>,
    query: String,
): List<SaveEditorField> {
    val normalizedQuery = query.trim()
    if (normalizedQuery.isEmpty()) return fields

    val matches = fields.filter { field ->
        field.displayLabel().contains(normalizedQuery, ignoreCase = true) ||
            field.path.toString().contains(normalizedQuery, ignoreCase = true) ||
            field.value.contains(normalizedQuery, ignoreCase = true)
    }
    val includedPaths = matches.mapTo(mutableSetOf()) { it.path }

    matches.forEach { match ->
        if (match.editable) {
            val parent = match.path.segments.dropLast(1)
            fields.asSequence()
                .filter { it.path.segments.dropLast(1) == parent }
                .forEach { includedPaths += it.path }
        } else {
            fields.asSequence()
                .filter { it.path.segments.size > match.path.segments.size }
                .filter { it.path.segments.take(match.path.segments.size) == match.path.segments }
                .forEach { includedPaths += it.path }
        }
    }

    val pathsWithAncestors = includedPaths.toMutableSet()
    includedPaths.forEach { path ->
        for (size in 1 until path.segments.size) {
            pathsWithAncestors += SavePath(path.segments.take(size))
        }
    }
    return fields.filter { it.path in pathsWithAncestors }
}

internal fun visibleSaveEditorRows(
    tree: List<SaveEditorTreeNode>,
    visiblePaths: Set<SavePath>,
    expandedPaths: Set<SavePath>,
    collapsedPaths: Set<SavePath>,
    searchActive: Boolean,
): List<VisibleSaveEditorRow> {
    val rows = mutableListOf<VisibleSaveEditorRow>()

    fun visit(node: SaveEditorTreeNode, depth: Int) {
        val field = node.field
        if (field.path !in visiblePaths) return

        val defaultExpanded = depth == 0 && node.isContainer
        val expanded = node.children.isNotEmpty() &&
            (
                field.path in expandedPaths ||
                    ((searchActive || defaultExpanded) && field.path !in collapsedPaths)
                )
        val descendantCount = if (node.isContainer) {
            node.children.sumOf { child ->
                (if (child.field.editable) 1 else 0) + child.countEditableDescendants()
            }
        } else {
            0
        }
        rows += VisibleSaveEditorRow(node, depth, expanded, descendantCount)

        if (expanded) node.children.forEach { visit(it, depth + 1) }
    }

    tree.forEach { visit(it, 0) }
    return rows
}

private fun SaveEditorTreeNode.countEditableDescendants(): Int =
    children.sumOf { (if (it.field.editable) 1 else 0) + it.countEditableDescendants() }

internal fun SaveEditorField.localLabel(): String = when (val segment = path.segments.lastOrNull()) {
    is SavePathSegment.Key -> segment.value
    is SavePathSegment.Index -> "[${segment.value}]"
    null -> label
}

internal fun SaveEditorField.displayLabel(): String {
    val sectionPrefix = "$section."
    return label.removePrefix(sectionPrefix).ifBlank { label }
}
