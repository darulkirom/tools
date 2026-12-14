package com.tools.core.designsystem

import com.tools.domain.model.AccessMethod
import com.tools.domain.model.FileRef
import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayLocationTest {

    @Test
    fun externalVolumeDocumentIsParsed() {
        val ref = FileRef(
            AccessMethod.SAF,
            "content://com.android.externalstorage.documents/tree/4A21-0000%3Avoice/document/4A21-0000%3Avoice%2Forang-susah-life-v1.dat",
        )
        assertEquals(DisplayLocation.External("voice/orang-susah-life-v1.dat"), ref.toDisplayLocation())
    }

    @Test
    fun externalVolumeTreeOnlyIsParsed() {
        val ref = FileRef(
            AccessMethod.SAF,
            "content://com.android.externalstorage.documents/tree/4A21-0000%3Avoice",
        )
        assertEquals(DisplayLocation.External("voice"), ref.toDisplayLocation())
    }

    @Test
    fun primaryVolumeIsInternal() {
        val ref = FileRef(
            AccessMethod.SAF,
            "content://com.android.externalstorage.documents/tree/primary%3ADownload%2Fvoice",
        )
        assertEquals(DisplayLocation.Internal("Download/voice"), ref.toDisplayLocation())
    }

    @Test
    fun volumeRootHasEmptyPath() {
        val ref = FileRef(
            AccessMethod.SAF,
            "content://com.android.externalstorage.documents/tree/primary%3A",
        )
        assertEquals(DisplayLocation.Internal(""), ref.toDisplayLocation())
    }

    @Test
    fun otherProviderNeverLeaksUri() {
        val ref = FileRef(
            AccessMethod.SAF,
            "content://com.android.providers.downloads.documents/document/msf%3A1234",
        )
        assertEquals(DisplayLocation.Other, ref.toDisplayLocation())
    }

    @Test
    fun shizukuPathIsKeptAsIs() {
        val ref = FileRef(AccessMethod.SHIZUKU, "/sdcard/Android/data")
        assertEquals(DisplayLocation.Shizuku("/sdcard/Android/data"), ref.toDisplayLocation())
    }
}
