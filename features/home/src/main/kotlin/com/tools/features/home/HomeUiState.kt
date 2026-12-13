package com.tools.features.home

import com.tools.domain.usecase.ToolItem

sealed interface HomeUiState {
    data object Loading : HomeUiState

    data object Error : HomeUiState

    data class Content(
        val favorites: List<ToolItem>,
        val recents: List<ToolItem>,
        val totalTools: Int,
        val availableTools: Int,
    ) : HomeUiState
}
