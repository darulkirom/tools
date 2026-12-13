package com.tools.domain.model

enum class HistoryType {
    TOOL_VIEWED,
    FAVORITE_ADDED,
}

data class HistoryEntry(
    val id: Long,
    val type: HistoryType,
    val toolId: String?,
    val timestamp: Long,
)
