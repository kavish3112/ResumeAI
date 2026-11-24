package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "resume_analyses",
    indices = [
        Index(value = ["userProfileId"]),
        Index(value = ["targetRole"]),
        Index(value = ["timestamp"])
    ]
)
data class ResumeEntity(
    @PrimaryKey val id: String,
    val userProfileId: String = UserProfileEntity.PRIMARY_USER_ID,
    val candidateName: String,
    val targetRole: String,
    val overallScore: Int,
    val scoreGrade: String,
    val scoreExplanation: String,
    val keywordRelevanceScore: Int = 0,
    val impactMetricsScore: Int = 0,
    val clarityLengthScore: Int = 0,
    val formattingStructureScore: Int = 0,
    val medianSalaryEstimate: Int = 0,
    val authenticityVerdict: String = "",
    val jobOpportunityRate: String,
    val jobOpportunitySummary: String,
    val fullResultJson: String,
    val timestamp: Long
)
