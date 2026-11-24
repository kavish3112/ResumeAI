package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "career_milestones")
data class CareerMilestoneEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val badgeCategory: String,
    val isUnlocked: Boolean,
    val unlockedAt: Long
)
