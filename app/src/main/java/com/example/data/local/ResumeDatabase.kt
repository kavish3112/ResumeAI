package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ResumeEntity::class,
        ParsedResumeEntity::class,
        UserProfileEntity::class,
        ScheduledInterviewEntity::class,
        VoiceNoteEntity::class,
        ResumeVersionEntity::class,
        JobApplicationEntity::class,
        InterviewSessionEntity::class,
        CareerMilestoneEntity::class,
        PendingSyncEntity::class,
        SalaryEstimateEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(ResumeTypeConverters::class)
abstract class ResumeDatabase : RoomDatabase() {
    abstract fun resumeDao(): ResumeDao
    abstract fun userProfileDao(): UserProfileDao

    companion object {
        @Volatile
        private var INSTANCE: ResumeDatabase? = null

        fun getDatabase(context: Context): ResumeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ResumeDatabase::class.java,
                    "resume_analyzer.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
