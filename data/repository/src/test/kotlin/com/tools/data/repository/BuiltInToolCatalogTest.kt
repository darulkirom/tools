package com.tools.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInToolCatalogTest {

    @Test
    fun toolIds_areUniqueAndNotBlank() {
        val ids = BuiltInToolCatalog.tools.map { it.id }

        assertTrue(ids.all { it.isNotBlank() })
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun contains_matchesOnlyKnownIds() {
        assertTrue(BuiltInToolCatalog.contains(BuiltInToolCatalog.SAVE_EDITOR))
        assertFalse(BuiltInToolCatalog.contains("unknown_tool"))
    }
}
