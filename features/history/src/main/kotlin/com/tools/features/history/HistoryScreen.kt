package com.tools.features.history

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.EmptyState
import com.tools.core.designsystem.components.LoadingState
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.toolPresentation
import com.tools.core.designsystem.toolsContentInsets
import com.tools.domain.model.HistoryEntry
import com.tools.domain.model.HistoryType

@Composable
fun HistoryRoute(
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryScreen(
        state = state,
        onClearHistory = viewModel::onClearHistory,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryScreen(
    state: HistoryUiState,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val scrollBehavior = rememberToolsTopBarScroll()
    val hasEntries = state is HistoryUiState.Content && state.entries.isNotEmpty()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = stringResource(R.string.history_title),
                actions = {
                    IconButton(onClick = { showClearDialog = true }, enabled = hasEntries) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = stringResource(R.string.history_clear_action),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        when (state) {
            HistoryUiState.Loading -> LoadingState(modifier = Modifier.padding(padding))

            HistoryUiState.Error -> EmptyState(
                icon = Icons.Filled.Warning,
                title = stringResource(R.string.history_error_title),
                body = stringResource(R.string.history_error_body),
                modifier = Modifier.padding(padding),
            )

            is HistoryUiState.Content -> if (state.entries.isEmpty()) {
                EmptyState(
                    icon = Icons.Filled.Delete,
                    title = stringResource(R.string.history_empty_title),
                    body = stringResource(R.string.history_empty_body),
                    modifier = Modifier.padding(padding),
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(state.entries, key = { it.id }) { entry ->
                        HistoryRow(entry, modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp))
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.history_clear_dialog_title)) },
            text = { Text(stringResource(R.string.history_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearHistory()
                    },
                ) {
                    Text(stringResource(R.string.history_clear_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.history_clear_cancel))
                }
            },
        )
    }
}

@Composable
private fun HistoryRow(entry: HistoryEntry, modifier: Modifier = Modifier) {
    val presentation = toolPresentation(entry.toolId)
    val toolName = stringResource(presentation.name)
    val headline = when (entry.type) {
        HistoryType.TOOL_VIEWED -> stringResource(R.string.history_event_viewed, toolName)
        HistoryType.FAVORITE_ADDED -> stringResource(R.string.history_event_favorited, toolName)
    }
    val timeLabel = DateUtils.getRelativeTimeSpanString(
        entry.timestamp,
        System.currentTimeMillis(),
        DateUtils.MINUTE_IN_MILLIS,
    ).toString()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (entry.type) {
                            HistoryType.TOOL_VIEWED -> presentation.icon
                            HistoryType.FAVORITE_ADDED -> Icons.Filled.Favorite
                        },
                        contentDescription = null,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(headline, style = MaterialTheme.typography.titleMedium)
                Text(
                    timeLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
