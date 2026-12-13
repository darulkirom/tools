package com.tools.domain.usecase

import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import com.tools.domain.model.ShizukuStatus
import com.tools.domain.repository.FileAccessRepository
import com.tools.domain.repository.ShizukuRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class GetFileMetadataUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    suspend operator fun invoke(ref: FileRef): FileMetadata = repository.metadata(ref)
}

class ListFilesUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    suspend operator fun invoke(directory: FileRef): List<FileMetadata> = repository.list(directory)
}

class CopyFileUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    suspend operator fun invoke(from: FileRef, to: FileRef): Long = repository.copy(from, to)
}

class PersistFilePermissionUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    operator fun invoke(ref: FileRef) = repository.persistPermission(ref)
}

class ReleaseFilePermissionUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    operator fun invoke(ref: FileRef) = repository.releasePermission(ref)
}

class GetSavedLocationsUseCase @Inject constructor(
    private val repository: FileAccessRepository,
) {
    suspend operator fun invoke(): List<FileMetadata> = repository.persistedGrants()
}

class ObserveShizukuStatusUseCase @Inject constructor(
    private val repository: ShizukuRepository,
) {
    operator fun invoke(): StateFlow<ShizukuStatus> = repository.status
}

class RefreshShizukuStatusUseCase @Inject constructor(
    private val repository: ShizukuRepository,
) {
    operator fun invoke() = repository.refresh()
}

class RequestShizukuPermissionUseCase @Inject constructor(
    private val repository: ShizukuRepository,
) {
    operator fun invoke() = repository.requestPermission()
}
