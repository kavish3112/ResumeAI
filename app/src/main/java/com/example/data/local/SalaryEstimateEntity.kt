package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "salary_estimates",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["targetRole"])
    ]
)
data class SalaryEstimateEntity(
    @PrimaryKey val id: String,
    val targetRole: String,
    val experienceLevel: String,
    val location: String,
    val currency: String = "USD",
    val minSalary: Int,
    val percentile25Salary: Int = 0,
    val medianSalary: Int,
    val percentile75Salary: Int = 0,
    val maxSalary: Int,
    val demandLevel: String = "High Demand",
    val yoyTrendPercent: String = "",
    val sourceBadge: String = "Gemini AI Market Estimate",
    val topPayingSkillsJson: String = "[]",
    val marketInsight: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
