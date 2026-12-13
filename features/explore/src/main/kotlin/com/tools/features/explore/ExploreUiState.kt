package com.tools.features.explore

import com.tools.domain.model.ToolCategory
import com.tools.domain.usecase.ToolItem

sealed interface ExploreUiState {
    data object Loading : ExploreUiState

    data object Error : ExploreUiState

    data class Content(
        val tools: List<ToolItem>,
        val categories: List<ToolCategory>,
        val query: String,
        val selectedCategory: ToolCategory?,
    ) : ExploreUiState
}
