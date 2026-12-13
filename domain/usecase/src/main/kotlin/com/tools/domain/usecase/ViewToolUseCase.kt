package com.tools.domain.usecase

import com.tools.domain.repository.ToolRepository
import javax.inject.Inject

/** Mencatat bahwa pengguna membuka detail sebuah tool (masuk recents dan riwayat). */
class ViewToolUseCase @Inject constructor(
    private val repository: ToolRepository,
) {
    suspend operator fun invoke(toolId: String) {
        repository.recordViewed(toolId)
    }
}
