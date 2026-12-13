package com.tools.domain.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ToolUseCasesTest {

    @Test
    fun observeTools_marksFavorites() = runTest {
        val repo = FakeToolRepository(
            tools = listOf(testTool("a"), testTool("b")),
            favorites = setOf("b"),
        )

        val result = ObserveToolsUseCase(repo)().first()

        assertEquals(listOf(false, true), result.map { it.isFavorite })
    }

    @Test
    fun observeRecentTools_keepsRecentOrderAndSkipsUnknownIds() = runTest {
        val repo = FakeToolRepository(
            tools = listOf(testTool("a"), testTool("b"), testTool("c")),
            recents = listOf("c", "ghost", "a"),
        )

        val result = ObserveRecentToolsUseCase(repo, ObserveToolsUseCase(repo))().first()

        assertEquals(listOf("c", "a"), result.map { it.tool.id })
    }

    @Test
    fun toggleFavorite_addsAndRemoves() = runTest {
        val repo = FakeToolRepository(tools = listOf(testTool("a")))
        val toggle = ToggleFavoriteUseCase(repo)

        toggle("a", true)
        assertEquals(setOf("a"), repo.observeFavoriteIds().first())

        toggle("a", false)
        assertEquals(emptySet<String>(), repo.observeFavoriteIds().first())
    }

    @Test
    fun viewTool_movesToolToFrontOfRecents() = runTest {
        val repo = FakeToolRepository(
            tools = listOf(testTool("a"), testTool("b")),
            recents = listOf("a", "b"),
        )

        ViewToolUseCase(repo)("b")

        assertEquals(listOf("b", "a"), repo.observeRecentIds(5).first())
    }
}
