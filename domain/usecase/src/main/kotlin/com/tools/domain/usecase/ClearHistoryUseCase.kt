package com.tools.domain.usecase

import com.tools.domain.repository.HistoryRepository
import javax.inject.Inject

class ClearHistoryUseCase @Inject constructor(
    private val repository: HistoryRepository,
) {
    suspend operator fun invoke() {
        repository.clearHistory()
    }
}
