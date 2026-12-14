package com.tools.core.navigation

object ToolsRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    const val TOOL_ID_ARG = "toolId"
    const val TOOL_DETAIL = "tool/{$TOOL_ID_ARG}"

    const val FILE_TOOLS = "file_tools"
    const val FILE_BACKUPS = "file_tools/backups"

    fun toolDetail(toolId: String): String = "tool/$toolId"

    /** Rute layar sebuah tool, atau null bila tool itu belum punya layar sendiri. */
    fun routeForTool(toolId: String): String? = when (toolId) {
        "save_editor" -> FILE_TOOLS
        "file_tools" -> FILE_TOOLS
        else -> null
    }
}
