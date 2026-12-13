package com.tools.features.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.ToolAvailability
import com.tools.domain.usecase.ObserveRecentToolsUseCase
import com.tools.domain.usecase.ObserveToolsUseCase
import com.tools.domain.usecase.ToggleFavoriteUseCase
import com.tools.domain.usecase.ToolItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    observeTools: ObserveToolsUseCase,
    observeRecentTools: ObserveRecentToolsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine<List<ToolItem>, List<ToolItem>, HomeUiState>(
            observeTools(),
            observeRecentTools(),
        ) { tools, recents ->
            HomeUiState.Content(
                favorites = tools.filter { it.isFavorite },
                recents = recents,
                totalTools = tools.size,
                availableTools = tools.count { it.tool.availability == ToolAvailability.AVAILABLE },
            )
        }
            .catch { emit(HomeUiState.Error) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = HomeUiState.Loading,
            )

    fun onToggleFavorite(toolId: String, favorite: Boolean) {
        viewModelScope.launch { toggleFavorite(toolId, favorite) }
    }
}
