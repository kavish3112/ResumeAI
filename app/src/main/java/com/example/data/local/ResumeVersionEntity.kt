package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "resume_versions")
data class ResumeVersionEntity(
    @PrimaryKey val id: String,
    val versionNumber: Int,
    val label: String,
    val targetRole: String,
    val resumeText: String,
    val overallScore: Int,
    val notes: String,
    val createdAt: Long
)
