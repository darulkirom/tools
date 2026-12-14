package com.tools.core.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolsRoutesTest {
    @Test
    fun saveEditorOpensFileToolsForFileSelection() {
        assertEquals(ToolsRoutes.FILE_TOOLS, ToolsRoutes.routeForTool("save_editor"))
    }
}
