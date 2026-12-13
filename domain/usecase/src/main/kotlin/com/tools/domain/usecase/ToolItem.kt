package com.tools.domain.usecase

import com.tools.domain.model.ToolInfo

/** Tool beserta status favorit milik pengguna. */
data class ToolItem(
    val tool: ToolInfo,
    val isFavorite: Boolean,
)
