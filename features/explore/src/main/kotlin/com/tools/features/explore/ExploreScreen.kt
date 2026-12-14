package com.tools.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.EmptyState
import com.tools.core.designsystem.components.ToolCard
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
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.explore_title)) },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        when (state) {
            ExploreUiState.Loading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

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
            OutlinedTextField(
                value = state.query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = androidx.compose.material3.MaterialTheme.shapes.extraLarge,
                placeholder = { Text(stringResource(R.string.explore_search_placeholder)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(R.string.explore_clear_search),
                            )
                        }
                    }
                },
            )
        }

        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = state.selectedCategory == null,
                        onClick = { onCategorySelected(null) },
                        label = { Text(stringResource(R.string.explore_filter_all)) },
                    )
                }
                items(state.categories, key = { it.name }) { category ->
                    FilterChip(
                        selected = state.selectedCategory == category,
                        onClick = { onCategorySelected(category) },
                        label = { Text(stringResource(category.labelRes())) },
                    )
                }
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
            items(visibleTools, key = { it.tool.id }) { item ->
                ToolCard(
                    tool = item.tool,
                    isFavorite = item.isFavorite,
                    onClick = { onToolClick(item.tool.id) },
                    onFavoriteClick = { onToggleFavorite(item.tool.id, !item.isFavorite) },
                )
            }
        }
    }
}
