package com.tools.domain.repository

import com.tools.domain.model.ToolInfo
import kotlinx.coroutines.flow.Flow

interface ToolRepository {
    fun observeTools(): Flow<List<ToolInfo>>

    fun observeFavoriteIds(): Flow<Set<String>>

    /** ID tool yang terakhir dilihat, yang terbaru lebih dulu. */
    fun observeRecentIds(limit: Int): Flow<List<String>>

    suspend fun setFavorite(toolId: String, favorite: Boolean)

    suspend fun recordViewed(toolId: String)
}
