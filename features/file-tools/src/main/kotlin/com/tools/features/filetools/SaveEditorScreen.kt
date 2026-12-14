package com.tools.features.filetools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.ToolsSearchField
import com.tools.core.designsystem.components.rememberToolsTopBarScroll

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
    var collapsedSections by remember(state.fields) { mutableStateOf(emptySet<String>()) }

    val scrollBehavior = rememberToolsTopBarScroll()
    val editableCount = remember(state.fields) { state.fields.count { it.editable } }
    val visibleFieldsBySection = remember(state.fields, searchQuery) {
        val query = searchQuery.trim()
        state.fields
            .filter { field ->
                query.isEmpty() ||
                    field.label.contains(query, ignoreCase = true) ||
                    field.path.toString().contains(query, ignoreCase = true) ||
                    field.value.contains(query, ignoreCase = true)
            }
            .groupBy { it.section }
    }
    val sectionCount = remember(state.fields) { state.fields.map { it.section }.distinct().size }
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
                        "$editableCount nilai · ${state.fields.size} entri di $sectionCount bagian",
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
                    if (it.isNotBlank()) collapsedSections = emptySet()
                },
                placeholder = "Cari nama atau nilai",
                clearDescription = "Hapus pencarian",
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (visibleFieldsBySection.isEmpty() && state.fields.isNotEmpty()) {
                    item(key = "no-results") {
                        Text(
                            "Tidak ada data dengan nama atau nilai tersebut.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                visibleFieldsBySection.forEach { (section, fields) ->
                    val isExpanded = section !in collapsedSections
                    item(key = "section:$section") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                                    Text(section, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        "${fields.count { it.editable }} nilai · ${fields.size} entri",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        collapsedSections = if (section in collapsedSections) {
                                            collapsedSections - section
                                        } else {
                                            collapsedSections + section
                                        }
                                    },
                                ) {
                                    Text(if (isExpanded) "Tutup" else "Buka")
                                }
                            }
                        }
                    }
                    if (isExpanded) {
                        items(fields, key = { "field:${it.path}" }) { field ->
                            Column(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(field.label, style = MaterialTheme.typography.titleSmall)
                                        if (!field.editable) {
                                            Text(
                                                field.type,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            field.value,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (field.editable) {
                                        OutlinedButton(
                                            onClick = { editing = field; input = field.value },
                                            enabled = !state.saving,
                                        ) {
                                            Text("Edit")
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }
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
