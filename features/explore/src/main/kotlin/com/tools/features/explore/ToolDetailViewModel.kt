package com.tools.features.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.core.navigation.ToolsRoutes
import com.tools.domain.usecase.ObserveToolsUseCase
import com.tools.domain.usecase.ToggleFavoriteUseCase
import com.tools.domain.usecase.ToolItem
import com.tools.domain.usecase.ViewToolUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ToolDetailUiState {
    data object Loading : ToolDetailUiState

    data object NotFound : ToolDetailUiState

    data object Error : ToolDetailUiState

    data class Found(val item: ToolItem) : ToolDetailUiState
}

@HiltViewModel
class ToolDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeTools: ObserveToolsUseCase,
    private val viewTool: ViewToolUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    private val toolId: String = checkNotNull(savedStateHandle[ToolsRoutes.TOOL_ID_ARG])

    val uiState: StateFlow<ToolDetailUiState> = observeTools()
        .map<List<ToolItem>, ToolDetailUiState> { items ->
            items.firstOrNull { it.tool.id == toolId }
                ?.let { ToolDetailUiState.Found(it) }
                ?: ToolDetailUiState.NotFound
        }
        .catch { emit(ToolDetailUiState.Error) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ToolDetailUiState.Loading,
        )

    init {
        viewModelScope.launch { viewTool(toolId) }
    }

    fun onToggleFavorite(favorite: Boolean) {
        viewModelScope.launch { toggleFavorite(toolId, favorite) }
    }
}
