package com.tools.features.filetools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.BackupKind
import com.tools.domain.model.FileAccessException
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import com.tools.domain.usecase.CopyFileUseCase
import com.tools.domain.usecase.CreateBackupUseCase
import com.tools.domain.usecase.GetFileMetadataUseCase
import com.tools.domain.usecase.GetSavedLocationsUseCase
import com.tools.domain.usecase.ListFilesUseCase
import com.tools.domain.usecase.ObserveShizukuStatusUseCase
import com.tools.domain.usecase.PersistFilePermissionUseCase
import com.tools.domain.usecase.RefreshShizukuStatusUseCase
import com.tools.domain.usecase.ReleaseFilePermissionUseCase
import com.tools.domain.usecase.RequestShizukuPermissionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FileToolsViewModel @Inject constructor(
    observeShizukuStatus: ObserveShizukuStatusUseCase,
    private val refreshShizukuStatus: RefreshShizukuStatusUseCase,
    private val requestShizukuPermission: RequestShizukuPermissionUseCase,
    private val getMetadata: GetFileMetadataUseCase,
    private val listFiles: ListFilesUseCase,
    private val copyFile: CopyFileUseCase,
    private val persistPermission: PersistFilePermissionUseCase,
    private val releasePermission: ReleaseFilePermissionUseCase,
    private val getSavedLocations: GetSavedLocationsUseCase,
    private val createBackup: CreateBackupUseCase,
) : ViewModel() {

    private val local = MutableStateFlow(FileToolsUiState())
    private var browseJob: Job? = null

    val uiState: StateFlow<FileToolsUiState> =
        combine(local, observeShizukuStatus()) { state, status -> state.copy(shizukuStatus = status) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = FileToolsUiState(),
            )

    init {
        refreshShizukuStatus()
        loadSavedLocations()
    }

    fun onRefreshShizuku() = refreshShizukuStatus()

    fun onRequestShizuku() = requestShizukuPermission()

    fun onFilePicked(ref: FileRef) {
        persistPermission(ref)
        viewModelScope.launch {
            guarded { getMetadata(ref) }?.let { metadata ->
                local.update { it.copy(selected = metadata) }
            }
            loadSavedLocations()
        }
    }

    fun onFolderPicked(ref: FileRef) {
        persistPermission(ref)
        viewModelScope.launch {
            guarded { getMetadata(ref) }?.let { open(it) }
            loadSavedLocations()
        }
    }

    fun onOpenLocation(location: FileMetadata) = open(location)

    fun onRemoveSavedLocation(location: FileMetadata) {
        releasePermission(location.ref)
        loadSavedLocations()
    }

    fun onEntryClick(entry: FileMetadata) {
        if (entry.isDirectory) {
            val trail = local.value.trail
            if (trail.isNotEmpty()) load(entry, trail + entry)
        } else {
            local.update { it.copy(selected = entry) }
        }
    }

    fun onSearchQueryChange(query: String) {
        local.update { it.copy(searchQuery = query) }
    }

    fun onEntryFilterChange(filter: FileEntryFilter) {
        local.update { it.copy(entryFilter = filter) }
    }

    fun onShizukuPathChange(path: String) {
        local.update { it.copy(shizukuPath = path) }
    }

    fun onOpenShizukuPath() {
        val path = local.value.shizukuPath.trim()
        if (!path.startsWith("/")) {
            showMessage(R.string.error_path_invalid)
            return
        }
        viewModelScope.launch {
            guarded { getMetadata(FileRef(AccessMethod.SHIZUKU, path)) }?.let { open(it) }
        }
    }

    fun onCloseSelected() {
        local.update { it.copy(selected = null) }
    }

    /** Mengembalikan true bila event back sudah dipakai di dalam layar ini. */
    fun onBack(): Boolean {
        val state = local.value
        return when {
            state.selected != null -> {
                local.update { it.copy(selected = null) }
                true
            }
            state.trail.size > 1 -> {
                load(state.trail[state.trail.size - 2], state.trail.dropLast(1))
                true
            }
            state.trail.size == 1 -> {
                browseJob?.cancel()
                local.update { it.copy(trail = emptyList(), entries = emptyList(), isLoading = false) }
                true
            }
            else -> false
        }
    }

    fun onBackupSelected() {
        val file = local.value.selected ?: return
        runBusy {
            val record = createBackup(file.ref, BackupKind.MANUAL)
            showMessage(R.string.msg_backup_created, listOf(record.originalName))
        }
    }

    fun onExportTargetPicked(target: FileRef) {
        val file = local.value.selected ?: return
        runBusy {
            copyFile(file.ref, target)
            showMessage(R.string.msg_exported)
        }
    }

    fun onMessageShown(id: Long) {
        local.update { if (it.message?.id == id) it.copy(message = null) else it }
    }

    private fun open(location: FileMetadata) {
        if (location.isDirectory) {
            load(location, listOf(location))
        } else {
            local.update { it.copy(selected = location) }
        }
    }

    private fun load(directory: FileMetadata, newTrail: List<FileMetadata>) {
        browseJob?.cancel()
        val before = local.value
        local.update { it.copy(trail = newTrail, entries = emptyList(), isLoading = true, selected = null) }
        browseJob = viewModelScope.launch {
            val result = guarded { listFiles(directory.ref) }
            if (result == null) {
                local.update { it.copy(trail = before.trail, entries = before.entries, isLoading = false) }
            } else {
                local.update { it.copy(entries = result, isLoading = false) }
            }
        }
    }

    private fun loadSavedLocations() {
        viewModelScope.launch {
            val saved = getSavedLocations()
            local.update { it.copy(savedLocations = saved) }
        }
    }

    private fun runBusy(block: suspend () -> Unit) {
        if (local.value.isBusy) return
        viewModelScope.launch {
            local.update { it.copy(isBusy = true) }
            try {
                guarded(block)
            } finally {
                local.update { it.copy(isBusy = false) }
            }
        }
    }

    private suspend fun <T> guarded(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: FileAccessException) {
            showMessage(e.failure.messageRes())
            null
        }

    private fun showMessage(res: Int, args: List<String> = emptyList()) {
        local.update { it.copy(message = UiMessage(res, args)) }
    }
}
