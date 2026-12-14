package com.tools.core.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class FileKindTest {

    @Test
    fun directoryIsAlwaysFolder() {
        assertEquals(FileKind.FOLDER, fileKindOf("voice.mp3", "audio/mpeg", isDirectory = true))
    }

    @Test
    fun extensionTakesPriorityOverMime() {
        assertEquals(FileKind.AUDIO, fileKindOf("1.MP3", "application/octet-stream", false))
        assertEquals(FileKind.JSON, fileKindOf("input.json", "application/octet-stream", false))
        assertEquals(FileKind.DATA, fileKindOf("orang-susah-life-v1.dat", "application/octet-stream", false))
    }

    @Test
    fun fallsBackToMimeWhenExtensionUnknown() {
        assertEquals(FileKind.IMAGE, fileKindOf("photo", "image/png", false))
        assertEquals(FileKind.TEXT, fileKindOf("notes", "text/plain", false))
        assertEquals(FileKind.XML, fileKindOf("layout", "application/xhtml+xml", false))
    }

    @Test
    fun unknownIsOther() {
        assertEquals(FileKind.OTHER, fileKindOf("mystery", null, false))
        assertEquals(FileKind.OTHER, fileKindOf("mystery.zzz", "application/octet-stream", false))
    }

    @Test
    fun extensionIsLowercaseWithoutDot() {
        assertEquals("mp3", fileExtension("Song.MP3"))
        assertEquals("", fileExtension("noextension"))
        assertEquals("", fileExtension("trailingdot."))
    }
}
