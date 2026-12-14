package com.tools.features.filetools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.ToolsSearchField
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.domain.saveeditor.SavePath

@Composable
fun SaveEditorRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SaveEditorViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<SaveEditorField?>(null) }
    var input by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var expandedPaths by remember { mutableStateOf(emptySet<SavePath>()) }
    var collapsedPaths by remember { mutableStateOf(emptySet<SavePath>()) }

    val scrollBehavior = rememberToolsTopBarScroll()
    val tree = remember(state.fields) { buildSaveEditorTree(state.fields) }
    val editableCount = remember(state.fields) { state.fields.count { it.editable } }
    val matchingFields = remember(state.fields, searchQuery) {
        searchSaveFields(state.fields, searchQuery)
    }
    val visibleRows = remember(tree, matchingFields, expandedPaths, collapsedPaths, searchQuery) {
        visibleSaveEditorRows(
            tree = tree,
            visiblePaths = matchingFields.mapTo(mutableSetOf()) { it.path },
            expandedPaths = expandedPaths,
            collapsedPaths = collapsedPaths,
            searchActive = searchQuery.isNotBlank(),
        )
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            ToolsLargeTopBar(
                title = state.fileName.ifBlank { "Save Editor" },
                scrollBehavior = scrollBehavior,
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "Data save",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        state.formatLabel.ifBlank { "Membaca format save…" },
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "$editableCount nilai · ${state.fields.size} field",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.loading || state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!state.loading && state.fields.isEmpty() && state.error == null) {
                Text("Dokumen tidak memiliki nilai yang dapat ditampilkan.")
            }
            ToolsSearchField(
                query = searchQuery,
                onQueryChange = {
                    searchQuery = it
                },
                placeholder = "Cari field, nama, atau nilai",
                clearDescription = "Hapus pencarian",
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (visibleRows.isEmpty() && state.fields.isNotEmpty()) {
                    item(key = "no-results") {
                        Text(
                            "Tidak ada field dengan nama atau nilai tersebut.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(visibleRows, key = { "field:${it.node.field.path}" }) { row ->
                    val node = row.node
                    val field = node.field
                    val path = field.path
                    val toggleExpanded = {
                        if (row.expanded) {
                            expandedPaths = expandedPaths - path
                            collapsedPaths = collapsedPaths + path
                        } else {
                            expandedPaths = expandedPaths + path
                            collapsedPaths = collapsedPaths - path
                        }
                    }
                    val rowColor = when {
                        row.depth == 0 && node.isContainer -> MaterialTheme.colorScheme.primaryContainer
                        node.isContainer -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (row.depth.coerceAtMost(4) * 12).dp),
                        shape = when {
                            row.depth == 0 -> MaterialTheme.shapes.extraLarge
                            node.isContainer -> MaterialTheme.shapes.large
                            else -> MaterialTheme.shapes.medium
                        },
                        colors = CardDefaults.cardColors(containerColor = rowColor),
                    ) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    field.localLabel(),
                                    style = if (node.isContainer) {
                                        MaterialTheme.typography.titleMedium
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                )
                            },
                            supportingContent = {
                                Text(
                                    if (node.isContainer) {
                                        when {
                                            node.children.isEmpty() -> field.value
                                            row.editableDescendantCount > 0 ->
                                                "${node.children.size} field langsung · ${row.editableDescendantCount} nilai"
                                            else -> "${node.children.size} item"
                                        }
                                    } else {
                                        field.value
                                    },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            overlineContent = if (field.editable) {
                                { Text(field.type, style = MaterialTheme.typography.labelSmall) }
                            } else {
                                null
                            },
                            trailingContent = {
                                when {
                                    field.editable -> TextButton(
                                        onClick = { editing = field; input = field.value },
                                        enabled = !state.saving,
                                    ) {
                                        Text("Edit")
                                    }
                                    node.children.isNotEmpty() -> TextButton(onClick = toggleExpanded) {
                                        Text(if (row.expanded) "Tutup" else "Buka")
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                            tonalElevation = if (node.isContainer) 1.dp else 0.dp,
                        )
                    }
                }
            }
            Button(
                onClick = viewModel::save,
                enabled = !state.loading && !state.saving && state.error == null && editableCount > 0,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (state.saving) "Menyimpan…" else "Simpan perubahan") }
        }
    }

    editing?.let { field ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Ubah " + field.label) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text(field.type) },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.edit(field, input)
                    editing = null
                }) { Text("Terapkan") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Batal") } },
        )
    }
}
