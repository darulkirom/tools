package com.tools.domain.usecase

import com.tools.domain.repository.ToolRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObserveToolsUseCase @Inject constructor(
    private val repository: ToolRepository,
) {
    operator fun invoke(): Flow<List<ToolItem>> =
        combine(repository.observeTools(), repository.observeFavoriteIds()) { tools, favorites ->
            tools.map { ToolItem(tool = it, isFavorite = it.id in favorites) }
        }
}
