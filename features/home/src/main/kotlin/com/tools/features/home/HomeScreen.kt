package com.tools.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.EmptyState
import com.tools.core.designsystem.components.LoadingState
import com.tools.core.designsystem.components.SectionHeader
import com.tools.core.designsystem.components.ToolCard
import com.tools.core.designsystem.components.ToolTile
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.toolsContentInsets

@Composable
fun HomeRoute(
    onToolClick: (String) -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onToolClick = onToolClick,
        onExploreClick = onExploreClick,
        onToggleFavorite = viewModel::onToggleFavorite,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeScreen(
    state: HomeUiState,
    onToolClick: (String) -> Unit,
    onExploreClick: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = rememberToolsTopBarScroll()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = stringResource(R.string.home_title),
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        when (state) {
            HomeUiState.Loading -> LoadingState(modifier = Modifier.padding(padding))

            HomeUiState.Error -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.home_error_title),
                body = stringResource(R.string.home_error_body),
                modifier = Modifier.padding(padding),
            )

            is HomeUiState.Content -> HomeContent(
                state = state,
                onToolClick = onToolClick,
                onExploreClick = onExploreClick,
                onToggleFavorite = onToggleFavorite,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Content,
    onToolClick: (String) -> Unit,
    onExploreClick: () -> Unit,
    onToggleFavorite: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "hero") {
            HeroCard(
                totalTools = state.totalTools,
                availableTools = state.availableTools,
                onExploreClick = onExploreClick,
            )
        }

        item(key = "favorites_header") {
            SectionHeader(text = stringResource(R.string.home_section_favorites))
        }
        if (state.favorites.isEmpty()) {
            item(key = "favorites_empty") {
                SectionHint(text = stringResource(R.string.home_favorites_empty))
            }
        } else {
            item(key = "favorites_row") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.favorites, key = { "fav_${it.tool.id}" }) { item ->
                        ToolTile(
                            tool = item.tool,
                            isFavorite = item.isFavorite,
                            onClick = { onToolClick(item.tool.id) },
                            onFavoriteClick = { onToggleFavorite(item.tool.id, !item.isFavorite) },
                        )
                    }
                }
            }
        }

        item(key = "recents_header") {
            SectionHeader(text = stringResource(R.string.home_section_recents))
        }
        if (state.recents.isEmpty()) {
            item(key = "recents_empty") {
                SectionHint(text = stringResource(R.string.home_recents_empty))
            }
        } else {
            items(state.recents, key = { "recent_${it.tool.id}" }) { item ->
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

@Composable
private fun HeroCard(
    totalTools: Int,
    availableTools: Int,
    onExploreClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.home_hero_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = stringResource(R.string.home_hero_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    count = availableTools,
                    label = stringResource(R.string.home_available_label),
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
                StatCard(
                    count = totalTools,
                    label = stringResource(R.string.home_catalog_label),
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Button(onClick = onExploreClick, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_explore_action))
            }
        }
    }
}

@Composable
private fun StatCard(
    count: Int,
    label: String,
    modifier: Modifier,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(text = count.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun SectionHint(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
