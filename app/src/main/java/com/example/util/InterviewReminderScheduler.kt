package com.example.util

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.CalendarContract
import com.example.data.model.ScheduledInterview

object InterviewReminderScheduler {

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(InterviewReminderReceiver.CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    InterviewReminderReceiver.CHANNEL_ID,
                    "Mock Interview Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Reminders before scheduled AI Mock Interview practice sessions."
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun scheduleReminder(context: Context, session: ScheduledInterview) {
        ensureNotificationChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val reminderOffsetMs = session.reminderMinutesBefore.coerceAtLeast(0) * 60_000L
        val rawTriggerAt = session.scheduledTimeMillis - reminderOffsetMs
        val now = System.currentTimeMillis()
        // If reminder time has already passed slightly for an immediate session, fire in 5s
        val triggerAtMillis = if (rawTriggerAt <= now) now + 5_000L else rawTriggerAt

        val intent = Intent(context, InterviewReminderReceiver::class.java).apply {
            putExtra(InterviewReminderReceiver.EXTRA_SESSION_ID, session.id)
            putExtra(InterviewReminderReceiver.EXTRA_TARGET_ROLE, session.targetRole)
            putExtra(InterviewReminderReceiver.EXTRA_REMINDER_MINUTES, session.reminderMinutesBefore)
            putExtra(InterviewReminderReceiver.EXTRA_IS_PREVIEW, false)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            session.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // setAndAllowWhileIdle requires no restricted exact-alarm permissions (Play Policy compliant)
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
    }

    fun cancelReminder(context: Context, sessionId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, InterviewReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            sessionId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun sendPreviewNotification(context: Context, targetRole: String) {
        InterviewReminderReceiver.showReminderNotification(
            context = context,
            sessionId = "preview_${targetRole.hashCode()}",
            targetRole = targetRole,
            leadMinutes = 15,
            isPreview = true
        )
    }

    /**
     * Zero-permission Android Calendar Intent to insert the mock interview into the user's Calendar app.
     */
    fun buildCalendarInsertIntent(session: ScheduledInterview): Intent {
        val endTimeMillis = session.scheduledTimeMillis + 45 * 60_000L
        val desc = buildString {
            append("AI Mock Interview practice session for ${session.targetRole} in ResumeAI.")
            if (session.notes.isNotBlank()) {
                append("\n\nFocus Notes: ${session.notes}")
            }
        }
        return Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, session.scheduledTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endTimeMillis)
            putExtra(CalendarContract.Events.TITLE, "Mock Interview: ${session.targetRole}")
            putExtra(CalendarContract.Events.DESCRIPTION, desc)
            putExtra(CalendarContract.Events.EVENT_LOCATION, "ResumeAI App")
        }
    }
}
