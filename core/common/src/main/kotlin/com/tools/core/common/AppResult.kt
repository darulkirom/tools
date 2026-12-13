package com.tools.core.common

import kotlinx.coroutines.CancellationException

/** Hasil operasi yang bisa gagal, tanpa melempar exception ke lapisan UI. */
sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: Throwable) : AppResult<Nothing>
}

/** Seperti [runCatching], tetapi [CancellationException] tetap dilempar ulang agar coroutine bisa dibatalkan. */
inline fun <T> appResultOf(block: () -> T): AppResult<T> =
    try {
        AppResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppResult.Failure(e)
    }
