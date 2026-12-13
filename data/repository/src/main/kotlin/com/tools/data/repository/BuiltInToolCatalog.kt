package com.tools.data.repository

import com.tools.domain.model.ToolAvailability
import com.tools.domain.model.ToolCategory
import com.tools.domain.model.ToolInfo

/**
 * Katalog tool bawaan. Status tool baru boleh menjadi AVAILABLE setelah
 * fiturnya benar-benar berfungsi dan teruji.
 */
object BuiltInToolCatalog {
    const val SAVE_EDITOR = "save_editor"
    const val FILE_TOOLS = "file_tools"

    val tools: List<ToolInfo> = listOf(
        ToolInfo(
            id = SAVE_EDITOR,
            category = ToolCategory.EDITORS,
            availability = ToolAvailability.COMING_SOON,
            plannedPhase = 3,
        ),
        ToolInfo(
            id = FILE_TOOLS,
            category = ToolCategory.FILES,
            availability = ToolAvailability.COMING_SOON,
            plannedPhase = 2,
        ),
    )

    fun contains(toolId: String): Boolean = tools.any { it.id == toolId }
}
