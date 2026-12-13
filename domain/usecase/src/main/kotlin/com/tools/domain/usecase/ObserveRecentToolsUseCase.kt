package com.tools.domain.usecase

import com.tools.domain.repository.ToolRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveRecentToolsUseCase @Inject constructor(
    private val repository: ToolRepository,
    private val observeTools: ObserveToolsUseCase,
) {
    operator fun invoke(limit: Int = DEFAULT_LIMIT): Flow<List<ToolItem>> =
        combine(observeTools(), repository.observeRecentIds(limit)) { items, recentIds ->
            val byId = items.associateBy { it.tool.id }
            recentIds.mapNotNull { byId[it] }
        }

    private companion object {
        const val DEFAULT_LIMIT = 5
    }
}
