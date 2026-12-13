package com.tools.core.designsystem

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.tools.domain.model.ToolAvailability
import com.tools.domain.model.ToolCategory

/** Teks dan ikon sebuah tool. Domain hanya menyimpan ID; presentasi dipetakan di sini. */
@Immutable
data class ToolPresentation(
    @StringRes val name: Int,
    @StringRes val description: Int,
    val icon: ImageVector,
)

fun toolPresentation(toolId: String?): ToolPresentation = when (toolId) {
    "save_editor" -> ToolPresentation(
        name = R.string.tool_save_editor_name,
        description = R.string.tool_save_editor_description,
        icon = Icons.Filled.Edit,
    )
    "file_tools" -> ToolPresentation(
        name = R.string.tool_file_tools_name,
        description = R.string.tool_file_tools_description,
        icon = Icons.Filled.Build,
    )
    else -> ToolPresentation(
        name = R.string.tool_unknown_name,
        description = R.string.tool_unknown_description,
        icon = Icons.Filled.Info,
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

/** Padding standar untuk daftar konten layar. */
val ScreenContentPadding = PaddingValues(horizontal = 16.dp_, vertical = 16.dp_)
