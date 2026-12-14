package com.tools.features.filetools

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.ToolsFilterChip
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
    var selectedType by remember { mutableStateOf("Semua") }
    var selectedSection by remember { mutableStateOf("Semua") }

    val scrollBehavior = rememberToolsTopBarScroll()
    val sections = remember(state.fields) { state.fields.map { it.section }.distinct() }
    val editableCount = remember(state.fields) { state.fields.count { it.editable } }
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
                        "Save siap diedit",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        state.formatLabel.ifBlank { "Membaca format save…" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        "$editableCount nilai dapat diedit · ${state.fields.size - editableCount} struktur",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
            Text(
                "Format yang belum didukung tidak akan diubah. Batas file 2 MiB; hasil dekompresi maksimal 8 MiB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.loading || state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!state.loading && state.fields.isEmpty() && state.error == null) {
                Text("Dokumen tidak memiliki nilai yang dapat ditampilkan.")
            }
            val visibleFields = remember(state.fields, searchQuery, selectedType, selectedSection) {
                val query = searchQuery.trim()
                state.fields.filter { field ->
                    val matchesQuery = query.isEmpty() ||
                        field.label.contains(query, ignoreCase = true) ||
                        field.path.toString().contains(query, ignoreCase = true) ||
                        field.value.contains(query, ignoreCase = true)
                    val matchesType = selectedType == "Semua" || field.type == selectedType
                    val matchesSection = selectedSection == "Semua" || field.section == selectedSection
                    matchesQuery && matchesType && matchesSection
                }
            }
            Text(
                "Menampilkan ${visibleFields.size} dari ${state.fields.size} item",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ToolsSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Cari key, path, atau value…",
                clearDescription = "Hapus pencarian",
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Semua", "Teks", "Angka", "Boolean", "Null", "Objek", "Daftar").forEach { type ->
                    ToolsFilterChip(
                        label = type,
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                    )
                }
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (listOf("Semua") + sections).forEach { section ->
                    ToolsFilterChip(
                        label = section,
                        selected = selectedSection == section,
                        onClick = { selectedSection = section },
                    )
                }
            }
            if (visibleFields.isEmpty() && state.fields.isNotEmpty()) {
                Text(
                    "Tidak ada field yang cocok dengan pencarian atau filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(visibleFields, key = { it.path.toString() }) { field ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = if (field.editable) {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            },
                        ),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                field.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (field.editable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                field.type,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (field.editable) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                field.value,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (field.editable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            if (field.editable) {
                                OutlinedButton(
                                    onClick = { editing = field; input = field.value },
                                    enabled = !state.saving,
                                ) {
                                    Text("Ubah nilai")
                                }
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
