package com.tools.features.filetools

import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileMetadata
import com.tools.domain.model.FileRef
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaveEditorAvailabilityTest {
    @Test
    fun supportsJsonAndDatFiles() {
        assertTrue(metadata("save.JSON").supportsSaveEditor())
        assertTrue(metadata("save.DAT").supportsSaveEditor())
        assertTrue(metadata("save.bin", mimeType = "application/json").supportsSaveEditor())
    }

    @Test
    fun rejectsDirectoriesAndUnsupportedFiles() {
        assertFalse(metadata("folder.dat", isDirectory = true).supportsSaveEditor())
        assertFalse(metadata("save.bin").supportsSaveEditor())
    }

    private fun metadata(
        name: String,
        mimeType: String? = null,
        isDirectory: Boolean = false,
    ) = FileMetadata(
        ref = FileRef(AccessMethod.SAF, "content://test/$name"),
        name = name,
        sizeBytes = 100,
        lastModified = null,
        mimeType = mimeType,
        isDirectory = isDirectory,
    )
}
