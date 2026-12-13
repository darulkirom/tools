package com.tools.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "backups")
data class BackupEntity(
    @PrimaryKey val id: String,
    val originalName: String,
    val sourceMethod: String,
    val sourceLocation: String,
    val createdAt: Long,
    val sizeBytes: Long,
    val sha256: String,
    val kind: String,
)
