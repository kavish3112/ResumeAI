package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "scheduled_interviews")
data class ScheduledInterviewEntity(
    @PrimaryKey val id: String,
    val targetRole: String,
    val scheduledTimeMillis: Long,
    val reminderMinutesBefore: Int,
    val notes: String,
    val addedToDeviceCalendar: Boolean,
    val createdAt: Long
)
