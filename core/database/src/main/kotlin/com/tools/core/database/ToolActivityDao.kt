package com.tools.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ToolActivityDao {

    @Query("SELECT toolId FROM favorite_tools ORDER BY addedAt DESC")
    abstract fun observeFavoriteIds(): Flow<List<String>>

    @Query("SELECT toolId FROM recent_tools ORDER BY lastViewedAt DESC LIMIT :limit")
    abstract fun observeRecentIds(limit: Int): Flow<List<String>>

    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT :limit")
    abstract fun observeHistory(limit: Int): Flow<List<HistoryEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun upsertFavorite(entity: FavoriteToolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    protected abstract suspend fun upsertRecent(entity: RecentToolEntity)

    @Insert
    protected abstract suspend fun insertHistory(entity: HistoryEntryEntity)

    @Query("DELETE FROM favorite_tools WHERE toolId = :toolId")
    abstract suspend fun deleteFavorite(toolId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_tools WHERE toolId = :toolId)")
    abstract suspend fun isFavorite(toolId: String): Boolean

    @Query("DELETE FROM history_entries")
    abstract suspend fun clearHistory()

    /** Menambah favorit dan mencatat riwayat dalam satu transaksi. Tidak mencatat ulang jika sudah favorit. */
    @Transaction
    open suspend fun addFavorite(toolId: String, now: Long) {
        if (isFavorite(toolId)) return
        upsertFavorite(FavoriteToolEntity(toolId = toolId, addedAt = now))
        insertHistory(HistoryEntryEntity(type = TYPE_FAVORITE_ADDED, toolId = toolId, timestamp = now))
    }

    /** Mencatat tool dilihat: memperbarui recents dan menambah riwayat dalam satu transaksi. */
    @Transaction
    open suspend fun recordViewed(toolId: String, now: Long) {
        upsertRecent(RecentToolEntity(toolId = toolId, lastViewedAt = now))
        insertHistory(HistoryEntryEntity(type = TYPE_TOOL_VIEWED, toolId = toolId, timestamp = now))
    }

    companion object {
        const val TYPE_TOOL_VIEWED = "TOOL_VIEWED"
        const val TYPE_FAVORITE_ADDED = "FAVORITE_ADDED"
    }
}
