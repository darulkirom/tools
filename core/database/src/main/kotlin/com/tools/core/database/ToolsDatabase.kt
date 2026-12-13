package com.tools.core.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FavoriteToolEntity::class,
        RecentToolEntity::class,
        HistoryEntryEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class ToolsDatabase : RoomDatabase() {
    abstract fun toolActivityDao(): ToolActivityDao
}
