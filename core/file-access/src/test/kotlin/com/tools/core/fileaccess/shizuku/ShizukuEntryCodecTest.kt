package com.tools.core.fileaccess.shizuku

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShizukuEntryCodecTest {

    @Test
    fun roundTrip_file() {
        val line = ShizukuEntryCodec.encode(isDirectory = false, size = 1234, lastModified = 99, name = "save.dat")

        val entry = ShizukuEntryCodec.decode(line)

        assertEquals(ShizukuEntryCodec.Entry(false, 1234, 99, "save.dat"), entry)
    }

    @Test
    fun roundTrip_directoryWithUnknownSize() {
        val line = ShizukuEntryCodec.encode(isDirectory = true, size = -1, lastModified = 0, name = "files")

        val entry = ShizukuEntryCodec.decode(line)!!

        assertTrue(entry.isDirectory)
        assertEquals(-1L, entry.size)
    }

    @Test
    fun names_withSpacesTabsAndSeparatorLikeCharacters_surviveRoundTrip() {
        val name = "my save\t(1) | final.dat"

        val entry = ShizukuEntryCodec.decode(ShizukuEntryCodec.encode(false, 1, 1, name))!!

        assertEquals(name, entry.name)
        assertFalse(entry.isDirectory)
    }

    @Test
    fun malformedLines_returnNull() {
        assertNull(ShizukuEntryCodec.decode(""))
        assertNull(ShizukuEntryCodec.decode("X\u001F1\u001F2\u001Fname"))
        assertNull(ShizukuEntryCodec.decode("F\u001Fabc\u001F2\u001Fname"))
        assertNull(ShizukuEntryCodec.decode("F\u001F1\u001F2"))
    }
}
