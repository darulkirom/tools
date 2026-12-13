package com.tools.features.explore

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.ToolCategory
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
class ExploreViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    observeTools: ObserveToolsUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val categoryName = savedStateHandle.getStateFlow<String?>(KEY_CATEGORY, null)

    val uiState: StateFlow<ExploreUiState> =
        combine<List<ToolItem>, String, String?, ExploreUiState>(
            observeTools(),
            query,
            categoryName,
        ) { items, currentQuery, currentCategory ->
            ExploreUiState.Content(
                tools = items,
                categories = items.map { it.tool.category }.distinct(),
                query = currentQuery,
                selectedCategory = ToolCategory.entries.firstOrNull { it.name == currentCategory },
            )
        }
            .catch { emit(ExploreUiState.Error) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = ExploreUiState.Loading,
            )

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun onCategorySelected(category: ToolCategory?) {
        savedStateHandle[KEY_CATEGORY] = category?.name
    }

    fun onToggleFavorite(toolId: String, favorite: Boolean) {
        viewModelScope.launch { toggleFavorite(toolId, favorite) }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val KEY_CATEGORY = "category"
    }
}
