package com.tools.core.navigation

object ToolsRoutes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val HISTORY = "history"
    const val SETTINGS = "settings"

    const val TOOL_ID_ARG = "toolId"
    const val TOOL_DETAIL = "tool/{$TOOL_ID_ARG}"

    fun toolDetail(toolId: String): String = "tool/$toolId"
}
