package com.tools.features.filetools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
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

    val scrollBehavior = rememberToolsTopBarScroll()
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
            Text("JSON · Edit terstruktur", style = MaterialTheme.typography.titleMedium)
            Text(
                "Batas file 2 MiB. Setiap penyimpanan membuat backup terlebih dahulu dan memverifikasi hasil tulis.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            if (state.loading || state.saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (!state.loading && state.fields.isEmpty() && state.error == null) {
                Text("Dokumen JSON kosong atau tidak memiliki nilai yang dapat ditampilkan.")
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.fields, key = { it.path.toString() }) { field ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(field.label, style = MaterialTheme.typography.titleSmall)
                            Text(field.type, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(field.value, style = MaterialTheme.typography.bodyLarge)
                            TextButton(
                                onClick = { editing = field; input = field.value },
                                enabled = !state.saving && field.type != "Null",
                            ) { Text("Ubah nilai") }
                        }
                    }
                }
            }
            Button(
                onClick = viewModel::save,
                enabled = !state.loading && !state.saving && state.error == null && state.fields.isNotEmpty(),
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
