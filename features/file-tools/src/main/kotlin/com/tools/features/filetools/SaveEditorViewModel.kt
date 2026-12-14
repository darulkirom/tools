package com.tools.features.filetools

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tools.data.saveeditor.SavePayloadCodec
import com.tools.domain.model.AccessMethod
import com.tools.domain.model.BackupKind
import com.tools.domain.model.FileRef
import com.tools.domain.repository.FileAccessRepository
import com.tools.domain.saveeditor.SaveDocument
import com.tools.domain.saveeditor.SaveDocumentEditor
import com.tools.domain.saveeditor.SaveDocumentException
import com.tools.domain.saveeditor.SavePath
import com.tools.domain.saveeditor.SavePathSegment
import com.tools.domain.saveeditor.SaveValue
import com.tools.domain.usecase.CreateBackupUseCase
import com.tools.domain.usecase.RestoreBackupUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SaveEditorField(
    val path: SavePath,
    val label: String,
    val value: String,
    val type: String,
)

data class SaveEditorUiState(
    val fileName: String = "",
    val formatLabel: String = "",
    val fields: List<SaveEditorField> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@HiltViewModel
class SaveEditorViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val files: FileAccessRepository,
    private val createBackup: CreateBackupUseCase,
    private val restoreBackup: RestoreBackupUseCase,
) : ViewModel() {
    private val payloadCodec = SavePayloadCodec()
    private val ref = FileRef(
        method = AccessMethod.valueOf(checkNotNull(savedState["method"])),
        location = checkNotNull(savedState["location"]),
    )
    private val state = MutableStateFlow(SaveEditorUiState())
    val uiState: StateFlow<SaveEditorUiState> = state.asStateFlow()
    private var openedPayload: SavePayloadCodec.Opened? = null
    private var document: SaveDocument? = null

    init { load() }

    fun edit(field: SaveEditorField, input: String) {
        val current = document ?: return
        try {
            val old = SaveDocumentEditor.read(current, field.path)
            val replacement = when (old) {
                is SaveValue.StringValue -> SaveValue.StringValue(input)
                is SaveValue.NumberValue -> SaveValue.NumberValue(input.trim())
                is SaveValue.BooleanValue -> {
                    if (input != "true" && input != "false") {
                        throw SaveDocumentException("Boolean hanya menerima true atau false")
                    }
                    SaveValue.BooleanValue(input == "true")
                }
                SaveValue.NullValue -> input.toSaveValue()
                is SaveValue.Object, is SaveValue.Array ->
                    throw SaveDocumentException("Tipe ini belum bisa diedit langsung")
            }
            document = SaveDocumentEditor.replace(current, field.path, replacement)
            state.update { it.copy(fields = flatten(checkNotNull(document).root), error = null) }
        } catch (error: Exception) {
            state.update { it.copy(error = error.message ?: "Nilai tidak valid") }
        }
    }

    fun save() {
        val current = document ?: return
        val payload = openedPayload ?: return
        if (state.value.saving) return
        viewModelScope.launch {
            state.update { it.copy(saving = true, error = null, message = null) }
            var backupId: String? = null
            try {
                backupId = createBackup(ref, BackupKind.MANUAL).id
                val bytes = payloadCodec.serialize(payload.copy(document = current))
                files.writeBytes(ref, bytes)
                val written = files.readBytes(ref, MAX_FILE_BYTES)
                if (!written.contentEquals(bytes)) {
                    throw IllegalStateException("Verifikasi gagal: isi file setelah disimpan berbeda")
                }
                state.update { it.copy(message = "Perubahan tersimpan. Backup sebelum edit tersedia.") }
            } catch (error: Exception) {
                val rollbackMessage = if (backupId != null) {
                    try {
                        restoreBackup(backupId, null)
                        " File dipulihkan dari backup otomatis."
                    } catch (rollback: Exception) {
                        " Pemulihan otomatis gagal: " + (rollback.message ?: "kesalahan tidak diketahui") + "."
                    }
                } else ""
                state.update {
                    it.copy(error = (error.message ?: "Gagal menyimpan file.") + rollbackMessage)
                }
            } finally {
                state.update { it.copy(saving = false) }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val metadata = files.metadata(ref)
                if (metadata.isDirectory) throw IllegalArgumentException("Pilih file, bukan folder.")
                if (metadata.sizeBytes > MAX_FILE_BYTES) {
                    throw IllegalArgumentException("File lebih besar dari batas editor 2 MiB.")
                }
                val bytes = files.readBytes(ref, MAX_FILE_BYTES)
                val opened = payloadCodec.parse(bytes, metadata.name)
                openedPayload = opened
                document = opened.document
                state.update {
                    it.copy(
                        fileName = metadata.name,
                        formatLabel = opened.displayFormat,
                        fields = flatten(opened.document.root),
                        loading = false,
                    )
                }
            } catch (error: Exception) {
                state.update {
                    it.copy(loading = false, error = error.message ?: "File tidak dapat dibuka oleh parser yang tersedia.")
                }
            }
        }
    }

    private fun flatten(root: SaveValue): List<SaveEditorField> {
        val result = mutableListOf<SaveEditorField>()
        fun visit(value: SaveValue, path: SavePath, label: String) {
            when (value) {
                is SaveValue.Object -> value.entries.forEach { (key, child) ->
                    visit(child, SavePath(path.segments + SavePathSegment.Key(key)), if (label.isEmpty()) key else label + "." + key)
                }
                is SaveValue.Array -> value.items.forEachIndexed { index, child ->
                    visit(child, SavePath(path.segments + SavePathSegment.Index(index)), label + "[" + index + "]")
                }
                is SaveValue.StringValue -> result += SaveEditorField(path, label, value.value, "Teks")
                is SaveValue.NumberValue -> result += SaveEditorField(path, label, value.raw, "Angka")
                is SaveValue.BooleanValue -> result += SaveEditorField(path, label, value.value.toString(), "Boolean")
                SaveValue.NullValue -> result += SaveEditorField(path, label, "null", "Null")
            }
        }
        visit(root, SavePath.Root, "root")
        return result
    }

    private fun String.toSaveValue(): SaveValue {
        val trimmed = trim()
        return when {
            trimmed == "null" -> SaveValue.NullValue
            trimmed == "true" -> SaveValue.BooleanValue(true)
            trimmed == "false" -> SaveValue.BooleanValue(false)
            JSON_NUMBER.matches(trimmed) -> SaveValue.NumberValue(trimmed)
            else -> SaveValue.StringValue(this)
        }
    }

    private companion object {
        const val MAX_FILE_BYTES = 2L * 1024 * 1024
        val JSON_NUMBER = Regex("""-?(?:0|[1-9][0-9]*)(?:\.[0-9]+)?(?:[eE][+-]?[0-9]+)?""")
    }
}
