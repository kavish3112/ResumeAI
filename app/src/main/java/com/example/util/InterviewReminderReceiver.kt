package com.example.util

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

class InterviewReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val sessionId = intent.getStringExtra(EXTRA_SESSION_ID) ?: "mock_interview"
        val targetRole = intent.getStringExtra(EXTRA_TARGET_ROLE) ?: "Mock Interview"
        val leadMinutes = intent.getIntExtra(EXTRA_REMINDER_MINUTES, 15)
        val isPreview = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)

        showReminderNotification(
            context = context,
            sessionId = sessionId,
            targetRole = targetRole,
            leadMinutes = leadMinutes,
            isPreview = isPreview
        )
    }

    companion object {
        const val CHANNEL_ID = "mock_interview_reminders"
        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_TARGET_ROLE = "extra_target_role"
        const val EXTRA_REMINDER_MINUTES = "extra_reminder_minutes"
        const val EXTRA_IS_PREVIEW = "extra_is_preview"

        fun showReminderNotification(
            context: Context,
            sessionId: String,
            targetRole: String,
            leadMinutes: Int,
            isPreview: Boolean = false
        ) {
            InterviewReminderScheduler.ensureNotificationChannel(context)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_mock_interview_role", targetRole)
            }

            val contentPendingIntent = PendingIntent.getActivity(
                context,
                sessionId.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val title = if (isPreview) {
                "Mock Interview Reminder Ready: $targetRole"
            } else {
                "Upcoming Mock Interview: $targetRole"
            }

            val body = when {
                isPreview -> "Push reminders are active! Tap to open ResumeAI and practice for $targetRole."
                leadMinutes <= 0 -> "Your scheduled AI Mock Interview session for $targetRole is starting now."
                else -> "Starts in $leadMinutes minutes. Review your Quick Interview Tips and warm up!"
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.notify(sessionId.hashCode(), notification)
        }
    }
}
