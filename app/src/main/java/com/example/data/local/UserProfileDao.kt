package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Dedicated Room DAO for managing local user profile records, resume analysis results,
 * and transactional profile-with-analyses queries.
 */
@Dao
interface UserProfileDao {

    // ---- User Profile Queries ----

    @Query("SELECT * FROM user_profiles ORDER BY updatedAt DESC")
    fun getAllProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    fun observeProfileById(profileId: String = UserProfileEntity.PRIMARY_USER_ID): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String = UserProfileEntity.PRIMARY_USER_ID): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: String)

    @Query("DELETE FROM user_profiles")
    suspend fun clearAllProfiles()

    // ---- Resume Analysis Queries ----

    @Query("SELECT * FROM resume_analyses ORDER BY timestamp DESC")
    fun getAllAnalyses(): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resume_analyses WHERE userProfileId = :profileId ORDER BY timestamp DESC")
    fun getAnalysesForProfile(profileId: String = UserProfileEntity.PRIMARY_USER_ID): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resume_analyses WHERE targetRole LIKE '%' || :roleQuery || '%' ORDER BY overallScore DESC, timestamp DESC")
    fun getAnalysesByTargetRole(roleQuery: String): Flow<List<ResumeEntity>>

    @Query("SELECT * FROM resume_analyses WHERE id = :id LIMIT 1")
    suspend fun getAnalysisById(id: String): ResumeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalysis(entity: ResumeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnalyses(entities: List<ResumeEntity>)

    @Query("DELETE FROM resume_analyses WHERE id = :id")
    suspend fun deleteAnalysisById(id: String)

    // ---- Relational Profile + Resume Analyses Queries ----

    @Transaction
    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    fun observeProfileWithAnalyses(
        profileId: String = UserProfileEntity.PRIMARY_USER_ID
    ): Flow<UserProfileWithAnalyses?>

    @Transaction
    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileWithAnalyses(
        profileId: String = UserProfileEntity.PRIMARY_USER_ID
    ): UserProfileWithAnalyses?

    @Transaction
    suspend fun saveProfileAndAnalysis(profile: UserProfileEntity, analysis: ResumeEntity) {
        upsertProfile(profile)
        insertAnalysis(analysis.copy(userProfileId = profile.id))
    }
}
