package com.tools.features.filetools

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.ShizukuStatus

internal enum class FileEntryFilter { ALL, FOLDERS, FILES }

internal const val DEFAULT_SHIZUKU_PATH = "/sdcard/Android/data"

/** Pesan sekali tampil. [id] membedakan dua pesan yang teksnya sama. */
@Immutable
data class UiMessage(
    @StringRes val res: Int,
    val args: List<String> = emptyList(),
    val id: Long = System.nanoTime(),
)

@Immutable
data class FileToolsUiState(
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val savedLocations: List<FileMetadata> = emptyList(),
    /** Folder yang sedang dijelajahi, dari akar sampai folder aktif. Kosong berarti layar awal. */
    val trail: List<FileMetadata> = emptyList(),
    val entries: List<FileMetadata> = emptyList(),
    val isLoading: Boolean = false,
    val selected: FileMetadata? = null,
    val isBusy: Boolean = false,
    val message: UiMessage? = null,
    val shizukuPath: String = DEFAULT_SHIZUKU_PATH,
    val searchQuery: String = "",
    val entryFilter: FileEntryFilter = FileEntryFilter.ALL,
)
