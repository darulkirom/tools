package com.tools.features.filetools

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.BackupException
import com.tools.domain.model.BackupIntegrity
import com.tools.domain.model.BackupRecord
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileRef
import com.tools.domain.usecase.DeleteBackupUseCase
import com.tools.domain.usecase.ObserveBackupsUseCase
import com.tools.domain.usecase.RestoreBackupUseCase
import com.tools.domain.usecase.VerifyBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface PendingBackupAction {
    val record: BackupRecord

    data class Restore(override val record: BackupRecord) : PendingBackupAction

    data class Delete(override val record: BackupRecord) : PendingBackupAction
}

@Immutable
data class BackupsUiState(
    val backups: List<BackupRecord> = emptyList(),
    val isLoaded: Boolean = false,
    val integrity: Map<String, BackupIntegrity> = emptyMap(),
    val busyIds: Set<String> = emptySet(),
    val pending: PendingBackupAction? = null,
    val message: UiMessage? = null,
)

private data class BackupsLocalState(
    val integrity: Map<String, BackupIntegrity> = emptyMap(),
    val busyIds: Set<String> = emptySet(),
    val pending: PendingBackupAction? = null,
    val exporting: BackupRecord? = null,
    val message: UiMessage? = null,
)

@HiltViewModel
class BackupsViewModel @Inject constructor(
    observeBackups: ObserveBackupsUseCase,
    private val verifyBackup: VerifyBackupUseCase,
    private val restoreBackup: RestoreBackupUseCase,
    private val deleteBackup: DeleteBackupUseCase,
) : ViewModel() {

    private val local = MutableStateFlow(BackupsLocalState())

    val uiState: StateFlow<BackupsUiState> =
        combine(observeBackups().catch { emit(emptyList()) }, local) { backups, state ->
            BackupsUiState(
                backups = backups,
                isLoaded = true,
                integrity = state.integrity,
                busyIds = state.busyIds,
                pending = state.pending,
                message = state.message,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BackupsUiState(),
        )

    fun onVerify(record: BackupRecord) {
        runFor(record) {
            val result = verifyBackup(record.id)
            local.update { it.copy(integrity = it.integrity + (record.id to result)) }
            val message = when (result) {
                BackupIntegrity.VALID -> R.string.msg_verified_valid
                BackupIntegrity.CORRUPTED -> R.string.msg_verified_corrupted
                BackupIntegrity.MISSING -> R.string.msg_verified_missing
            }
            showMessage(message)
        }
    }

    fun onRestoreRequested(record: BackupRecord) {
        local.update { it.copy(pending = PendingBackupAction.Restore(record)) }
    }

    fun onDeleteRequested(record: BackupRecord) {
        local.update { it.copy(pending = PendingBackupAction.Delete(record)) }
    }

    fun onDismissPending() {
        local.update { it.copy(pending = null) }
    }

    fun onConfirmPending() {
        val action = local.value.pending ?: return
        local.update { it.copy(pending = null) }
        when (action) {
            is PendingBackupAction.Restore -> runFor(action.record) {
                restoreBackup(action.record.id, null)
                showMessage(R.string.msg_restored)
            }
            is PendingBackupAction.Delete -> runFor(action.record) {
                deleteBackup(action.record.id)
                local.update { it.copy(integrity = it.integrity - action.record.id) }
                showMessage(R.string.msg_deleted)
            }
        }
    }

    fun onExportRequested(record: BackupRecord) {
        local.update { it.copy(exporting = record) }
    }

    fun onExportTargetPicked(target: FileRef) {
        val record = local.value.exporting ?: return
        local.update { it.copy(exporting = null) }
        runFor(record) {
            restoreBackup(record.id, target)
            showMessage(R.string.msg_exported)
        }
    }

    fun onMessageShown(id: Long) {
        local.update { if (it.message?.id == id) it.copy(message = null) else it }
    }

    private fun runFor(record: BackupRecord, block: suspend () -> Unit) {
        if (record.id in local.value.busyIds) return
        viewModelScope.launch {
            local.update { it.copy(busyIds = it.busyIds + record.id) }
            try {
                block()
            } catch (e: BackupException) {
                showMessage(e.failure.messageRes())
            } catch (e: FileAccessException) {
                showMessage(e.failure.messageRes())
            } finally {
                local.update { it.copy(busyIds = it.busyIds - record.id) }
            }
        }
    }

    private fun showMessage(res: Int) {
        local.update { it.copy(message = UiMessage(res)) }
    }
}
