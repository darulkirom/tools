package com.tools.domain.repository

import com.tools.domain.model.HistoryEntry
import kotlinx.coroutines.flow.Flow

interface HistoryRepository {
    fun observeHistory(): Flow<List<HistoryEntry>>

    suspend fun clearHistory()
}
