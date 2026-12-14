package com.tools.features.explore

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.AvailabilityBadge
import com.tools.core.designsystem.components.EmptyState
import com.tools.core.designsystem.components.ToolIcon
import com.tools.core.designsystem.components.LoadingState
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.labelRes
import com.tools.core.designsystem.toolPresentation
import com.tools.core.designsystem.toolsContentInsets
import com.tools.core.navigation.ToolsRoutes
import com.tools.domain.model.ToolAvailability
import com.tools.core.designsystem.R as DesignR

@Composable
fun ToolDetailRoute(
    onBack: () -> Unit,
    onOpenTool: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ToolDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ToolDetailScreen(
        state = state,
        onBack = onBack,
        onToggleFavorite = viewModel::onToggleFavorite,
        onOpenTool = onOpenTool,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ToolDetailScreen(
    state: ToolDetailUiState,
    onBack: () -> Unit,
    onToggleFavorite: (Boolean) -> Unit,
    onOpenTool: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollBehavior = rememberToolsTopBarScroll()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = stringResource(R.string.detail_open_action),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        when (state) {
            ToolDetailUiState.Loading -> LoadingState(modifier = Modifier.padding(padding))

            ToolDetailUiState.NotFound -> EmptyState(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.detail_not_found_title),
                body = stringResource(R.string.detail_not_found_body),
                modifier = Modifier.padding(padding),
            )

            ToolDetailUiState.Error -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.explore_error_title),
                body = stringResource(R.string.explore_error_body),
                modifier = Modifier.padding(padding),
            )

            is ToolDetailUiState.Found -> ToolDetailContent(
                state = state,
                onToggleFavorite = onToggleFavorite,
                onOpenTool = onOpenTool,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
private fun ToolDetailContent(
    state: ToolDetailUiState.Found,
    onToggleFavorite: (Boolean) -> Unit,
    onOpenTool: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tool = state.item.tool
    val presentation = toolPresentation(tool.id)
    val canOpen = tool.availability == ToolAvailability.AVAILABLE && ToolsRoutes.routeForTool(tool.id) != null
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ToolIcon(presentation = presentation, size = 96.dp)
        Text(
            text = stringResource(presentation.name),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(
            text = stringResource(presentation.description),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DetailRow(label = stringResource(R.string.detail_category_label)) {
                    Text(
                        text = stringResource(tool.category.labelRes()),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                DetailRow(label = stringResource(R.string.detail_status_label)) {
                    AvailabilityBadge(
                        availability = tool.availability,
                    )
                }
            }
        }

        if (tool.availability != ToolAvailability.AVAILABLE) {
            Text(
                text = stringResource(R.string.detail_development_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (canOpen) {
            Button(
                onClick = { onOpenTool(tool.id) },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Text(text = stringResource(R.string.detail_open_action))
            }
        }

        FilledTonalButton(
            onClick = { onToggleFavorite(!state.item.isFavorite) },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Icon(
                imageVector = if (state.item.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (state.item.isFavorite) R.string.detail_favorite_remove else R.string.detail_favorite_add,
                ),
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}
