package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "job_applications")
data class JobApplicationEntity(
    @PrimaryKey val id: String,
    val jobTitle: String,
    val companyName: String,
    val location: String,
    val salaryRange: String,
    val status: String,
    val notes: String,
    val jobUrl: String,
    val updatedAt: Long
)
