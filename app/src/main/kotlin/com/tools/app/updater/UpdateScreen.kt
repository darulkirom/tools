package com.tools.app.updater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.toolsContentInsets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateScreen(
    onBack: () -> Unit,
    installDownloadedOnOpen: Boolean = false,
    model: UpdateViewModel = viewModel(),
) {
    val state by model.state.collectAsState()
    val scrollBehavior = rememberToolsTopBarScroll()

    LaunchedEffect(installDownloadedOnOpen, state.downloaded) {
        if (installDownloadedOnOpen && state.downloaded) model.installDownloaded()
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = "Pembaruan aplikasi",
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                color = if (state.version != null) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                contentColor = if (state.version != null) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("VERSI TERPASANG", style = MaterialTheme.typography.labelLarge)
                    Text(BuildConfig.VERSION_NAME, style = MaterialTheme.typography.headlineLarge)
                    Text(
                        text = state.version?.let { "Pembaruan tersedia · $it" }
                            ?: "Tidak ada pembaruan baru yang diketahui.",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (state.checking || state.downloading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Button(
                onClick = model::check,
                enabled = !state.checking && !state.downloading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.checking) "Memeriksa…" else "Periksa pembaruan")
            }

            if (state.version != null) {
                if (state.notes.isNotBlank()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Catatan rilis", style = MaterialTheme.typography.titleMedium)
                            Text(state.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Button(
                    onClick = model::download,
                    enabled = !state.downloading && !state.checking,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        when {
                            state.downloading -> "Mengunduh…"
                            state.downloaded -> "Pasang pembaruan"
                            else -> "Unduh dan pasang"
                        },
                    )
                }
            }

            OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Tutup")
            }
        }
    }
}
