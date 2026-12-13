package com.tools.domain.usecase

import com.tools.domain.repository.ToolRepository
import javax.inject.Inject

class ToggleFavoriteUseCase @Inject constructor(
    private val repository: ToolRepository,
) {
    suspend operator fun invoke(toolId: String, favorite: Boolean) {
        repository.setFavorite(toolId, favorite)
    }
}
