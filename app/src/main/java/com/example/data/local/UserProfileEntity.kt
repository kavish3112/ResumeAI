package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "user_profiles",
    indices = [
        Index(value = ["email"]),
        Index(value = ["updatedAt"])
    ]
)
data class UserProfileEntity(
    @PrimaryKey val id: String = PRIMARY_USER_ID,
    val fullName: String,
    val email: String = "",
    val phone: String = "",
    val location: String = "",
    val headline: String = "",
    val targetRole: String = "",
    val experienceLevel: String = "",
    val summary: String = "",
    val linkedinUrl: String = "",
    val githubOrPortfolioUrl: String = "",
    val skills: List<String> = emptyList(),
    val certifications: List<String> = emptyList(),
    val educationSummary: String = "",
    val linkedInOAuthConnected: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val PRIMARY_USER_ID = "primary_user"
    }
}

data class UserProfileWithAnalyses(
    @Embedded val profile: UserProfileEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "userProfileId"
    )
    val analyses: List<ResumeEntity>
)
