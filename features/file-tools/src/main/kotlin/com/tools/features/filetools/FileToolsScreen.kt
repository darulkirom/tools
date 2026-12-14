package com.tools.features.filetools

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.ToolsIcons
import com.tools.core.designsystem.components.ToolsLargeTopBar
import com.tools.core.designsystem.components.ToolsSearchField
import com.tools.core.designsystem.components.ToolsFilterChip
import com.tools.core.designsystem.components.rememberToolsTopBarScroll
import com.tools.core.designsystem.toolsContentInsets
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import com.tools.domain.model.ShizukuStatus
import com.tools.core.designsystem.R as DesignR

@Composable
fun FileToolsRoute(
    onBack: () -> Unit,
    onOpenBackups: () -> Unit,
    onOpenSaveEditor: (FileRef) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FileToolsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.onFilePicked(it.toSafRef()) }
    }
    val openFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        uri?.let { viewModel.onFolderPicked(it.toSafRef()) }
    }
    val exportFile = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        uri?.let { viewModel.onExportTargetPicked(it.toSafRef()) }
    }

    // Pengguna mungkin menjalankan Shizuku lalu kembali ke aplikasi ini.
    LifecycleResumeEffect(Unit) {
        viewModel.onRefreshShizuku()
        onPauseOrDispose { }
    }
    BackHandler(enabled = state.trail.isNotEmpty()) { viewModel.onBack() }

    val actions = FileToolsActions(
        onBack = { if (!viewModel.onBack()) onBack() },
        onOpenBackups = onOpenBackups,
        onPickFile = { openFile.launch(arrayOf("*/*")) },
        onPickFolder = { openFolder.launch(null) },
        onRequestShizuku = viewModel::onRequestShizuku,
        onRefreshShizuku = viewModel::onRefreshShizuku,
        onOpenLocation = viewModel::onOpenLocation,
        onRemoveLocation = viewModel::onRemoveSavedLocation,
        onEntryClick = viewModel::onEntryClick,
        onShizukuPathChange = viewModel::onShizukuPathChange,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onEntryFilterChange = viewModel::onEntryFilterChange,
        onOpenShizukuPath = viewModel::onOpenShizukuPath,
        onCloseSelected = viewModel::onCloseSelected,
        onBackup = viewModel::onBackupSelected,
        onEditSave = { state.selected?.let { onOpenSaveEditor(it.ref) } },
        onExport = { state.selected?.let { exportFile.launch(it.name) } },
        onMessageShown = viewModel::onMessageShown,
    )
    FileToolsScreen(state = state, actions = actions, modifier = modifier)
}

private fun Uri.toSafRef() = FileRef(AccessMethod.SAF, toString())

internal class FileToolsActions(
    val onBack: () -> Unit,
    val onOpenBackups: () -> Unit,
    val onPickFile: () -> Unit,
    val onPickFolder: () -> Unit,
    val onRequestShizuku: () -> Unit,
    val onRefreshShizuku: () -> Unit,
    val onOpenLocation: (FileMetadata) -> Unit,
    val onRemoveLocation: (FileMetadata) -> Unit,
    val onEntryClick: (FileMetadata) -> Unit,
    val onShizukuPathChange: (String) -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onEntryFilterChange: (FileEntryFilter) -> Unit,
    val onOpenShizukuPath: () -> Unit,
    val onCloseSelected: () -> Unit,
    val onBackup: () -> Unit,
    val onEditSave: () -> Unit,
    val onExport: () -> Unit,
    val onMessageShown: (Long) -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FileToolsScreen(
    state: FileToolsUiState,
    actions: FileToolsActions,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message
    val messageText = message?.let { stringResource(it.res, *it.args.toTypedArray()) }
    LaunchedEffect(message?.id) {
        if (message != null && messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            actions.onMessageShown(message.id)
        }
    }

    val scrollBehavior = rememberToolsTopBarScroll()
    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            ToolsLargeTopBar(
                title = state.trail.lastOrNull()?.name ?: stringResource(R.string.filetools_title),
                onBack = actions.onBack,
                actions = {
                    TextButton(onClick = actions.onOpenBackups) {
                        Text(stringResource(R.string.filetools_backups_action))
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
        contentWindowInsets = toolsContentInsets,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        if (state.trail.isEmpty()) {
            RootContent(state = state, actions = actions, modifier = Modifier.padding(padding))
        } else {
            BrowserContent(state = state, actions = actions, modifier = Modifier.padding(padding))
        }
    }

    state.selected?.let { file ->
        FileDetailSheet(
            file = file,
            busy = state.isBusy,
            onDismiss = actions.onCloseSelected,
            onBackup = actions.onBackup,
            onEditSave = actions.onEditSave,
            onExport = actions.onExport,
        )
    }
}

@Composable
private fun RootContent(
    state: FileToolsUiState,
    actions: FileToolsActions,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "access") {
            AccessCard(
                status = state.shizukuStatus,
                onRequest = actions.onRequestShizuku,
                onRefresh = actions.onRefreshShizuku,
            )
        }
        item(key = "pick") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = actions.onPickFile, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.filetools_pick_file))
                }
                OutlinedButton(onClick = actions.onPickFolder, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.filetools_pick_folder))
                }
            }
        }
        if (state.shizukuStatus == ShizukuStatus.READY) {
            item(key = "shizuku_browse") {
                ShizukuBrowseCard(
                    path = state.shizukuPath,
                    onPathChange = actions.onShizukuPathChange,
                    onOpen = actions.onOpenShizukuPath,
                )
            }
        }
        item(key = "saved_title") {
            Text(
                text = stringResource(R.string.filetools_saved_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp, start = 4.dp),
            )
        }
        if (state.savedLocations.isEmpty()) {
            item(key = "saved_empty") {
                Text(
                    text = stringResource(R.string.filetools_saved_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }
        } else {
            items(state.savedLocations, key = { it.ref.location }) { location ->
                ListItem(
                    modifier = Modifier.clickable { actions.onOpenLocation(location) },
                    headlineContent = { Text(location.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { EntrySummary(location) },
                    leadingContent = {
                        Icon(
                            imageVector = if (location.isDirectory) ToolsIcons.Folder else ToolsIcons.File,
                            contentDescription = null,
                        )
                    },
                    trailingContent = {
                        TextButton(onClick = { actions.onRemoveLocation(location) }) {
                            Text(stringResource(R.string.filetools_saved_release))
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun AccessCard(
    status: ShizukuStatus,
    onRequest: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.filetools_access_title),
                style = MaterialTheme.typography.titleMedium,
            )
            AccessRow(
                title = stringResource(R.string.access_saf_title),
                summary = stringResource(R.string.access_saf_summary),
            )
            HorizontalDivider()
            AccessRow(
                title = stringResource(R.string.access_shizuku_title),
                summary = stringResource(status.summaryRes()),
            )
            when (status) {
                ShizukuStatus.PERMISSION_REQUIRED, ShizukuStatus.PERMISSION_DENIED ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onRequest) { Text(stringResource(R.string.shizuku_action_request)) }
                        OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.shizuku_action_refresh)) }
                    }
                ShizukuStatus.READY -> Unit
                else ->
                    OutlinedButton(onClick = onRefresh) { Text(stringResource(R.string.shizuku_action_refresh)) }
            }
        }
    }
}

@Composable
private fun AccessRow(title: String, summary: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        Text(
            text = summary,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShizukuBrowseCard(
    path: String,
    onPathChange: (String) -> Unit,
    onOpen: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.filetools_shizuku_browse_title),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = path,
                onValueChange = onPathChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.filetools_shizuku_path_label)) },
            )
            Button(onClick = onOpen) { Text(stringResource(R.string.filetools_shizuku_open)) }
        }
    }
}

@Composable
private fun BrowserContent(
    state: FileToolsUiState,
    actions: FileToolsActions,
    modifier: Modifier = Modifier,
) {
    val visibleEntries = remember(state.entries, state.searchQuery, state.entryFilter) {
        val query = state.searchQuery.trim()
        state.entries.filter { entry ->
            val matchesQuery = query.isEmpty() || entry.name.contains(query, ignoreCase = true)
            val matchesFilter = when (state.entryFilter) {
                FileEntryFilter.ALL -> true
                FileEntryFilter.FOLDERS -> entry.isDirectory
                FileEntryFilter.FILES -> !entry.isDirectory
            }
            matchesQuery && matchesFilter
        }
    }
    Column(modifier = modifier.fillMaxSize()) {
        if (state.isLoading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ToolsSearchField(
                query = state.searchQuery,
                onQueryChange = actions.onSearchQueryChange,
                placeholder = stringResource(R.string.browser_search_hint),
                clearDescription = stringResource(R.string.browser_search_clear),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ToolsFilterChip(
                    selected = state.entryFilter == FileEntryFilter.ALL,
                    onClick = { actions.onEntryFilterChange(FileEntryFilter.ALL) },
                    label = stringResource(R.string.browser_filter_all),
                )
                ToolsFilterChip(
                    selected = state.entryFilter == FileEntryFilter.FOLDERS,
                    onClick = { actions.onEntryFilterChange(FileEntryFilter.FOLDERS) },
                    label = stringResource(R.string.browser_filter_folders),
                )
                ToolsFilterChip(
                    selected = state.entryFilter == FileEntryFilter.FILES,
                    onClick = { actions.onEntryFilterChange(FileEntryFilter.FILES) },
                    label = stringResource(R.string.browser_filter_files),
                )
            }
        }
        if (!state.isLoading && state.entries.isEmpty()) {
            Text(
                text = stringResource(R.string.browser_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
        } else if (!state.isLoading && visibleEntries.isEmpty()) {
            Text(
                text = stringResource(R.string.browser_search_no_results),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(24.dp),
            )
        }
        LazyColumn(modifier = Modifier.weight(1f)) {
            items(visibleEntries, key = { it.ref.location }) { entry ->
                ListItem(
                    modifier = Modifier.clickable { actions.onEntryClick(entry) },
                    headlineContent = { Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = { EntrySummary(entry) },
                    leadingContent = {
                        Icon(
                            imageVector = if (entry.isDirectory) ToolsIcons.Folder else ToolsIcons.File,
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }
}

@Composable
private fun EntrySummary(entry: FileMetadata) {
    val context = LocalContext.current
    val text = if (entry.isDirectory) {
        stringResource(R.string.kind_folder)
    } else {
        formatSize(context, entry.sizeBytes) + " · " + formatDate(context, entry.lastModified)
    }
    Text(text)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FileDetailSheet(
    file: FileMetadata,
    busy: Boolean,
    onDismiss: () -> Unit,
    onBackup: () -> Unit,
    onEditSave: () -> Unit,
    onExport: () -> Unit,
) {
    val context = LocalContext.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(text = file.name, style = MaterialTheme.typography.titleLarge)
            DetailLine(
                label = stringResource(R.string.detail_access),
                value = stringResource(
                    if (file.ref.method == AccessMethod.SAF) R.string.access_saf else R.string.access_shizuku,
                ),
            )
            DetailLine(
                label = stringResource(R.string.detail_location),
                value = if (file.ref.method == AccessMethod.SAF) Uri.decode(file.ref.location) else file.ref.location,
            )
            DetailLine(
                label = stringResource(R.string.detail_size),
                value = formatSize(context, file.sizeBytes),
            )
            DetailLine(
                label = stringResource(R.string.detail_modified),
                value = formatDate(context, file.lastModified),
            )
            DetailLine(
                label = stringResource(R.string.detail_type),
                value = file.mimeType ?: stringResource(R.string.type_unknown),
            )
            if (busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Button(onClick = onBackup, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_backup))
            }
            if (!file.isDirectory && (file.name.endsWith(".json", ignoreCase = true) || file.mimeType == "application/json")) {
                OutlinedButton(onClick = onEditSave, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka Save Editor (JSON)")
                }
            }
            OutlinedButton(onClick = onExport, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_export))
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
