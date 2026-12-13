package com.tools.data.repository

import com.tools.core.database.HistoryEntryEntity
import com.tools.core.database.ToolActivityDao
import com.tools.domain.model.HistoryEntry
import com.tools.domain.model.HistoryType
import com.tools.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val dao: ToolActivityDao,
) : HistoryRepository {

    override fun observeHistory(): Flow<List<HistoryEntry>> =
        dao.observeHistory(MAX_ENTRIES).map { entities -> entities.mapNotNull { it.toDomain() } }

    override suspend fun clearHistory() {
        dao.clearHistory()
    }

    private fun HistoryEntryEntity.toDomain(): HistoryEntry? {
        val historyType = HistoryType.entries.firstOrNull { it.name == type } ?: return null
        return HistoryEntry(id = id, type = historyType, toolId = toolId, timestamp = timestamp)
    }

    private companion object {
        const val MAX_ENTRIES = 200
    }
}
