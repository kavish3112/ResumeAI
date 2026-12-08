package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ResumeDao {
    @Query("SELECT * FROM resume_analyses ORDER BY timestamp DESC")
    fun getAllAnalyses(): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resume_analyses WHERE id = :id LIMIT 1")
    suspend fun getAnalysisById(id: String): ResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(entity: ResumeEntity)

    @Query("DELETE FROM resume_analyses WHERE id = :id")
    suspend fun deleteAnalysis(id: String)

    @Query("DELETE FROM resume_analyses")
    suspend fun clearAll()

    // Parsed Resumes
    @Query("SELECT * FROM parsed_resumes ORDER BY timestamp DESC")
    fun getAllParsedResumes(): Flow<List<ParsedResumeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParsedResume(entity: ParsedResumeEntity)

    @Query("DELETE FROM parsed_resumes WHERE id = :id")
    suspend fun deleteParsedResume(id: String)

    @Query("DELETE FROM parsed_resumes")
    suspend fun clearAllParsedResumes()

    // Scheduled Mock Interviews
    @Query("SELECT * FROM scheduled_interviews ORDER BY scheduledTimeMillis ASC")
    fun getAllScheduledInterviews(): Flow<List<ScheduledInterviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScheduledInterview(entity: ScheduledInterviewEntity)

    @Query("DELETE FROM scheduled_interviews WHERE id = :id")
    suspend fun deleteScheduledInterview(id: String)

    // Voice-to-Text Notes
    @Query("SELECT * FROM voice_notes ORDER BY createdAt DESC")
    fun getAllVoiceNotes(): Flow<List<VoiceNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVoiceNote(entity: VoiceNoteEntity)

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteVoiceNote(id: String)

    // Resume Versions
    @Query("SELECT * FROM resume_versions ORDER BY versionNumber DESC, createdAt DESC")
    fun getAllResumeVersions(): Flow<List<ResumeVersionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResumeVersion(entity: ResumeVersionEntity)

    @Query("DELETE FROM resume_versions WHERE id = :id")
    suspend fun deleteResumeVersion(id: String)

    // Job Application Tracker
    @Query("SELECT * FROM job_applications ORDER BY updatedAt DESC")
    fun getAllJobApplications(): Flow<List<JobApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJobApplication(entity: JobApplicationEntity)

    @Query("DELETE FROM job_applications WHERE id = :id")
    suspend fun deleteJobApplication(id: String)

    // Interview Performance History
    @Query("SELECT * FROM interview_sessions ORDER BY timestamp ASC")
    fun getAllInterviewSessions(): Flow<List<InterviewSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInterviewSession(entity: InterviewSessionEntity)

    // Career Milestones
    @Query("SELECT * FROM career_milestones ORDER BY unlockedAt DESC")
    fun getAllCareerMilestones(): Flow<List<CareerMilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCareerMilestone(entity: CareerMilestoneEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCareerMilestonesIgnore(entities: List<CareerMilestoneEntity>)

    // Offline Sync Queue
    @Query("SELECT * FROM pending_sync_items ORDER BY createdAt ASC")
    fun getAllPendingSyncItems(): Flow<List<PendingSyncEntity>>

    @Query("SELECT * FROM pending_sync_items WHERE status = 'PENDING' ORDER BY createdAt ASC")
    suspend fun getPendingSyncItemsOnce(): List<PendingSyncEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPendingSyncItem(entity: PendingSyncEntity)

    @Query("DELETE FROM pending_sync_items WHERE id = :id")
    suspend fun deletePendingSyncItem(id: String)

    // Historical Salary Estimates
    @Query("SELECT * FROM salary_estimates ORDER BY timestamp DESC")
    fun getAllSalaryEstimates(): Flow<List<SalaryEstimateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryEstimate(entity: SalaryEstimateEntity)

    @Query("DELETE FROM salary_estimates WHERE id = :id")
    suspend fun deleteSalaryEstimate(id: String)

    @Query("DELETE FROM salary_estimates")
    suspend fun clearSalaryEstimates()
}
