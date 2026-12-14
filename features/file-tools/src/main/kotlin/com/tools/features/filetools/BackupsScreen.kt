package com.tools.features.filetools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tools.core.designsystem.components.EmptyState
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupKind
import com.tools.domain.model.BackupRecord
import com.tools.domain.model.FileRef
import androidx.compose.foundation.layout.Box
import com.tools.core.designsystem.R as DesignR

@Composable
fun BackupsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BackupsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { uri ->
        uri?.let { viewModel.onExportTargetPicked(FileRef(AccessMethod.SAF, it.toString())) }
    }
    BackupsScreen(
        state = state,
        onBack = onBack,
        onVerify = viewModel::onVerify,
        onRestore = viewModel::onRestoreRequested,
        onDelete = viewModel::onDeleteRequested,
        onExport = { record ->
            viewModel.onExportRequested(record)
            exportLauncher.launch(record.originalName)
        },
        onConfirmPending = viewModel::onConfirmPending,
        onDismissPending = viewModel::onDismissPending,
        onMessageShown = viewModel::onMessageShown,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BackupsScreen(
    state: BackupsUiState,
    onBack: () -> Unit,
    onVerify: (BackupRecord) -> Unit,
    onRestore: (BackupRecord) -> Unit,
    onDelete: (BackupRecord) -> Unit,
    onExport: (BackupRecord) -> Unit,
    onConfirmPending: () -> Unit,
    onDismissPending: () -> Unit,
    onMessageShown: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = state.message
    val messageText = message?.let { stringResource(it.res, *it.args.toTypedArray()) }
    LaunchedEffect(message?.id) {
        if (message != null && messageText != null) {
            snackbarHostState.showSnackbar(messageText)
            onMessageShown(message.id)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backups_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(DesignR.string.cd_navigate_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        when {
            !state.isLoaded -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            state.backups.isEmpty() -> EmptyState(
                icon = Icons.Filled.Info,
                title = stringResource(R.string.backups_empty_title),
                body = stringResource(R.string.backups_empty_body),
                modifier = Modifier.padding(padding),
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.backups, key = { it.id }) { record ->
                    BackupCard(
                        record = record,
                        integrity = state.integrity[record.id],
                        busy = record.id in state.busyIds,
                        onVerify = { onVerify(record) },
                        onRestore = { onRestore(record) },
                        onExport = { onExport(record) },
                        onDelete = { onDelete(record) },
                    )
                }
            }
        }
    }

    state.pending?.let { action ->
        val restoring = action is PendingBackupAction.Restore
        AlertDialog(
            onDismissRequest = onDismissPending,
            title = {
                Text(stringResource(if (restoring) R.string.dialog_restore_title else R.string.dialog_delete_title))
            },
            text = {
                Text(
                    stringResource(
                        if (restoring) R.string.dialog_restore_body else R.string.dialog_delete_body,
                        action.record.originalName,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmPending) {
                    Text(stringResource(if (restoring) R.string.action_restore else R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPending) { Text(stringResource(R.string.dialog_cancel)) }
            },
        )
    }
}

@Composable
private fun BackupCard(
    record: BackupRecord,
    integrity: BackupIntegrity?,
    busy: Boolean,
    onVerify: () -> Unit,
    onRestore: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val kind = stringResource(
        if (record.kind == BackupKind.AUTO) R.string.backup_kind_auto else R.string.backup_kind_manual,
    )
    val source = if (record.source.method == AccessMethod.SAF) {
        Uri.decode(record.source.location)
    } else {
        record.source.location
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = record.originalName, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(
                    R.string.backup_details,
                    kind,
                    formatSize(context, record.sizeBytes),
                    formatDate(context, record.createdAt),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.backup_source, source),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (integrity != null) {
                val (label, color) = when (integrity) {
                    BackupIntegrity.VALID -> R.string.integrity_valid to MaterialTheme.colorScheme.primary
                    BackupIntegrity.CORRUPTED -> R.string.integrity_corrupted to MaterialTheme.colorScheme.error
                    BackupIntegrity.MISSING -> R.string.integrity_missing to MaterialTheme.colorScheme.error
                }
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                )
            }
            if (busy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onVerify, enabled = !busy) { Text(stringResource(R.string.action_verify)) }
                TextButton(onClick = onRestore, enabled = !busy) { Text(stringResource(R.string.action_restore)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onExport, enabled = !busy) { Text(stringResource(R.string.action_export)) }
                TextButton(onClick = onDelete, enabled = !busy) { Text(stringResource(R.string.action_delete)) }
            }
        }
    }
}
