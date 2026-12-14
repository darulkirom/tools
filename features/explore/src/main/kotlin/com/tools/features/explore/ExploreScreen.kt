package com.tools.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.EmptyState
import com.tools.core.designsystem.components.LoadingState
import com.tools.core.designsystem.components.ToolGridCard
import com.tools.core.designsystem.components.ToolsFilterChip
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.ToolsSearchField
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.labelRes
import com.tools.core.designsystem.toolPresentation
import com.tools.core.designsystem.toolsContentInsets
import com.tools.domain.model.ToolCategory

@Composable
fun ExploreRoute(
    onToolClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ExploreScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        onToolClick = onToolClick,
        onToggleFavorite = viewModel::onToggleFavorite,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ExploreScreen(
    state: ExploreUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (ToolCategory?) -> Unit,
    onToolClick: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = rememberToolsTopBarScroll()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = stringResource(R.string.explore_title),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        when (state) {
            ExploreUiState.Loading -> LoadingState(modifier = Modifier.padding(padding))

            ExploreUiState.Error -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.explore_error_title),
                body = stringResource(R.string.explore_error_body),
                modifier = Modifier.padding(padding),
            )

            is ExploreUiState.Content -> ExploreContent(
                state = state,
                onQueryChange = onQueryChange,
                onCategorySelected = onCategorySelected,
                onToolClick = onToolClick,
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun ExploreContent(
    state: ExploreUiState.Content,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (ToolCategory?) -> Unit,
    onToolClick: (String) -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    val visibleTools = remember(resources, state.tools, state.query, state.selectedCategory) {
        val needle = state.query.trim()
        state.tools.filter { item ->
            val categoryMatches = state.selectedCategory == null ||
                item.tool.category == state.selectedCategory
            val presentation = toolPresentation(item.tool.id)
            val textMatches = needle.isEmpty() ||
                resources.getString(presentation.name).contains(needle, ignoreCase = true) ||
                resources.getString(presentation.description).contains(needle, ignoreCase = true)
            categoryMatches && textMatches
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "search") {
            ToolsSearchField(
                query = state.query,
                onQueryChange = onQueryChange,
                placeholder = stringResource(R.string.explore_search_placeholder),
                clearDescription = stringResource(R.string.explore_clear_search),
            )
        }

        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    ToolsFilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onCategorySelected(null) },
                        label = stringResource(R.string.explore_filter_all),
                    )
                }
                items(state.categories, key = { it.name }) { category ->
                    ToolsFilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                        label = stringResource(category.labelRes()),
                    )
                }
            }
        }

        item(key = "result_count") {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Text(
                    text = stringResource(R.string.explore_results_count, visibleTools.size),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        if (visibleTools.isEmpty()) {
            item(key = "no_results") {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = stringResource(R.string.explore_no_results_title),
                    body = stringResource(R.string.explore_no_results_body),
                )
            }
        } else {
            item(key = "tool_grid") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    maxItemsInEachRow = 2,
                ) {
                    visibleTools.forEach { item ->
                        ToolGridCard(
                            tool = item.tool,
                            isFavorite = item.isFavorite,
                            onClick = { onToolClick(item.tool.id) },
                            onFavoriteClick = { onToggleFavorite(item.tool.id, !item.isFavorite) },
                            modifier = Modifier.fillMaxWidth(0.48f),
                        )
                    }
                }
            }
        }
    }
}
