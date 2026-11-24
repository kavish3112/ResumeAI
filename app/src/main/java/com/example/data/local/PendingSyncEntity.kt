package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_sync_items")
data class PendingSyncEntity(
    @PrimaryKey val id: String,
    val operationType: String,
    val payloadText: String,
    val targetRole: String,
    val createdAt: Long,
    val status: String
)
