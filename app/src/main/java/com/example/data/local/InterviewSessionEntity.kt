package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "interview_sessions")
data class InterviewSessionEntity(
    @PrimaryKey val id: String,
    val targetRole: String,
    val overallScore: Int,
    val technicalScore: Int,
    val clarityScore: Int,
    val problemSolvingScore: Int,
    val questionCount: Int,
    val timestamp: Long
)
