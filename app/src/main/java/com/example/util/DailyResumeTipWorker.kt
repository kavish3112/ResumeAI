package com.example.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.concurrent.TimeUnit

private val Context.dailyTipDataStore by preferencesDataStore(name = "daily_tip_prefs")

class DailyResumeTipWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val tips = listOf(
            "Quantify 3 bullets today: replace 'worked on' with latency %, revenue $, or user scale.",
            "Mirror top job-description keywords inside your most recent work experience section.",
            "Keep resume bullet points concise (1-2 lines max) and lead every line with an ownership verb.",
            "Add a dedicated Project Experience block highlighting architecture trade-offs and measurable outcomes.",
            "Check your ATS score after tailoring your Headline and Summary to match the exact target title."
        )
        val dayIndex = ((System.currentTimeMillis() / (1000L * 60 * 60 * 24)) % tips.size).toInt().coerceIn(0, tips.lastIndex)
        val chosenTip = inputData.getString(KEY_CUSTOM_TIP) ?: tips[dayIndex]

        showDailyTipNotification(applicationContext, chosenTip)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "daily_resume_tips_channel"
        const val UNIQUE_WORK_NAME = "ResumeAIDailyTipWork"
        const val KEY_CUSTOM_TIP = "custom_tip"
        private const val NOTIFICATION_ID = 4401

        private val DAILY_TIPS_ENABLED_KEY = booleanPreferencesKey("daily_tips_enabled")

        fun dailyTipsEnabledFlow(context: Context): Flow<Boolean> {
            return context.dailyTipDataStore.data.map { prefs ->
                prefs[DAILY_TIPS_ENABLED_KEY] ?: false
            }
        }

        suspend fun setDailyTipsEnabled(context: Context, enabled: Boolean) {
            context.dailyTipDataStore.edit { prefs ->
                prefs[DAILY_TIPS_ENABLED_KEY] = enabled
            }
            if (enabled) {
                scheduleDailyTips(context)
            } else {
                cancelDailyTips(context)
            }
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        "Daily Resume Tips",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Daily actionable resume optimization and career strategy advice."
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        fun scheduleDailyTips(context: Context) {
            ensureChannel(context)
            val request = PeriodicWorkRequestBuilder<DailyResumeTipWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancelDailyTips(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        }

        fun sendTestTipNow(context: Context) {
            ensureChannel(context)
            val oneTime = OneTimeWorkRequestBuilder<DailyResumeTipWorker>().build()
            WorkManager.getInstance(context).enqueue(oneTime)
            showDailyTipNotification(
                context,
                "Daily Resume Tip: Lead every experience bullet with an active verb + measurable metric (%, $, latency, or users)."
            )
        }

        fun showDailyTipNotification(context: Context, tipText: String) {
            ensureChannel(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("ResumeAI Daily Resume Tip")
                .setContentText(tipText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(tipText))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            } catch (_: SecurityException) {
                // Gracefully ignore if notification permission was revoked
            }
        }
    }
}
