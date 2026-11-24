package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "parsed_resumes")
data class ParsedResumeEntity(
    @PrimaryKey val id: String,
    val candidateName: String,
    val email: String,
    val phone: String,
    val linkedinOrGithub: String,
    val targetRole: String,
    val summary: String,
    val skillsJson: String,
    val experienceJson: String,
    val projectsJson: String = "[]",
    val education: String,
    val yearsOfExperience: String,
    val rawText: String,
    val timestamp: Long
)
