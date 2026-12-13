package com.tools.domain.usecase

import com.tools.domain.model.ToolAvailability
import com.tools.domain.model.ToolCategory
import com.tools.domain.model.ToolInfo
import com.tools.domain.repository.ToolRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeToolRepository(
    tools: List<ToolInfo>,
    favorites: Set<String> = emptySet(),
    recents: List<String> = emptyList(),
) : ToolRepository {
    private val toolsFlow = MutableStateFlow(tools)
    private val favoritesFlow = MutableStateFlow(favorites)
    private val recentsFlow = MutableStateFlow(recents)

    override fun observeTools(): Flow<List<ToolInfo>> = toolsFlow

    override fun observeFavoriteIds(): Flow<Set<String>> = favoritesFlow

    override fun observeRecentIds(limit: Int): Flow<List<String>> =
        recentsFlow.map { it.take(limit) }

    override suspend fun setFavorite(toolId: String, favorite: Boolean) {
        favoritesFlow.value = if (favorite) favoritesFlow.value + toolId else favoritesFlow.value - toolId
    }

    override suspend fun recordViewed(toolId: String) {
        recentsFlow.value = listOf(toolId) + recentsFlow.value.filterNot { it == toolId }
    }
}

fun testTool(id: String) = ToolInfo(
    id = id,
    category = ToolCategory.UTILITIES,
    availability = ToolAvailability.COMING_SOON,
    plannedPhase = 2,
)
