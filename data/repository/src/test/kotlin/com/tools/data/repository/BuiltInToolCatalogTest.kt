package com.tools.data.repository

import com.tools.domain.model.ToolAvailability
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

    @Test
    fun saveEditor_isAvailable() {
        val saveEditor = BuiltInToolCatalog.tools.single { it.id == BuiltInToolCatalog.SAVE_EDITOR }

        assertEquals(ToolAvailability.AVAILABLE, saveEditor.availability)
    }
}
