package com.tools.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.tools.domain.model.ToolAvailability
import com.tools.domain.model.ToolCategory

/** Peran warna container yang dipakai ikon sebuah tool. */
enum class ToolAccent { PRIMARY, SECONDARY, TERTIARY }

/** Bentuk Material Expressive yang menjadi identitas visual sebuah tool. */
enum class ToolShapeKind { COOKIE, CLOVER, SUNNY, GEM }

/** Teks, ikon, warna, dan bentuk sebuah tool. Domain hanya menyimpan ID; presentasi dipetakan di sini. */
@Immutable
data class ToolPresentation(
    @StringRes val name: Int,
    @StringRes val description: Int,
    val icon: ImageVector,
    val accent: ToolAccent,
    val shapeKind: ToolShapeKind,
)

fun toolPresentation(toolId: String?): ToolPresentation = when (toolId) {
    "save_editor" -> ToolPresentation(
        name = R.string.tool_save_editor_name,
        description = R.string.tool_save_editor_description,
        icon = Icons.Filled.Edit,
        accent = ToolAccent.TERTIARY,
        shapeKind = ToolShapeKind.CLOVER,
    )
    "file_tools" -> ToolPresentation(
        name = R.string.tool_file_tools_name,
        description = R.string.tool_file_tools_description,
        icon = Icons.Filled.Build,
        accent = ToolAccent.PRIMARY,
        shapeKind = ToolShapeKind.COOKIE,
    )
    else -> ToolPresentation(
        name = R.string.tool_unknown_name,
        description = R.string.tool_unknown_description,
        icon = Icons.Filled.Info,
        accent = ToolAccent.SECONDARY,
        shapeKind = ToolShapeKind.GEM,
    )
}

@StringRes
fun ToolCategory.labelRes(): Int = when (this) {
    ToolCategory.EDITORS -> R.string.category_editors
    ToolCategory.FILES -> R.string.category_files
    ToolCategory.UTILITIES -> R.string.category_utilities
}

@StringRes
fun ToolAvailability.labelRes(): Int = when (this) {
    ToolAvailability.AVAILABLE -> R.string.availability_available
    ToolAvailability.COMING_SOON -> R.string.availability_coming_soon
}
