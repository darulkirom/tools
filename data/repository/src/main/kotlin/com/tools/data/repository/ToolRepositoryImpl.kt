package com.tools.data.repository

import com.tools.core.database.ToolActivityDao
import com.tools.domain.model.ToolInfo
import com.tools.domain.repository.ToolRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ToolRepositoryImpl @Inject constructor(
    private val dao: ToolActivityDao,
) : ToolRepository {

    override fun observeTools(): Flow<List<ToolInfo>> = flowOf(BuiltInToolCatalog.tools)

    override fun observeFavoriteIds(): Flow<Set<String>> =
        dao.observeFavoriteIds().map { it.toSet() }

    override fun observeRecentIds(limit: Int): Flow<List<String>> =
        dao.observeRecentIds(limit)

    override suspend fun setFavorite(toolId: String, favorite: Boolean) {
        if (!BuiltInToolCatalog.contains(toolId)) return
        if (favorite) {
            dao.addFavorite(toolId, System.currentTimeMillis())
        } else {
            dao.deleteFavorite(toolId)
        }
    }

    override suspend fun recordViewed(toolId: String) {
        if (!BuiltInToolCatalog.contains(toolId)) return
        dao.recordViewed(toolId, System.currentTimeMillis())
    }
}
