package com.tools.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Versi 2 menambahkan tabel backups. Data favorit, recents, dan riwayat tidak disentuh. */
val MIGRATION_1_2: Migration = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS backups (" +
                "id TEXT NOT NULL, " +
                "originalName TEXT NOT NULL, " +
                "sourceMethod TEXT NOT NULL, " +
                "sourceLocation TEXT NOT NULL, " +
                "createdAt INTEGER NOT NULL, " +
                "sizeBytes INTEGER NOT NULL, " +
                "sha256 TEXT NOT NULL, " +
                "kind TEXT NOT NULL, " +
                "PRIMARY KEY(id))",
        )
    }
}
