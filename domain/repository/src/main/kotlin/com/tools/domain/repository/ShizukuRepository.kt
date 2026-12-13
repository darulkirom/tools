package com.tools.domain.repository

import com.tools.domain.model.ShizukuStatus
import kotlinx.coroutines.flow.StateFlow

interface ShizukuRepository {
    val status: StateFlow<ShizukuStatus>

    fun refresh()

    fun requestPermission()
}
