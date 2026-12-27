package com.example.studytracker.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.studytracker.R
import com.example.studytracker.data.Topic
import com.example.studytracker.data.addDays
import com.example.studytracker.data.dueOn
import com.example.studytracker.data.todayCalendar
import java.util.Calendar

object StudyNotifications {
    const val CHANNEL_ID = "study"
    const val EXTRA_ID = "notification_id"
    const val EXTRA_TITLE = "notification_title"
    const val EXTRA_BODY = "notification_body"

    private const val TIMER_ID = 999
    private const val DAYS_AHEAD = 14

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notif_channel_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun scheduleAt(
        context: Context,
        id: Int,
        title: String,
        body: String,
        triggerAtMillis: Long,
    ) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pending = createAlarmPendingIntent(context, id, title, body)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending,
            )
        }
    }

    private fun createAlarmPendingIntent(
        context: Context,
        id: Int,
        title: String,
        body: String,
    ): PendingIntent {
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            putExtra(EXTRA_ID, id)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        return PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    /**
     * Schedules the next 14 days of study reminders:
     * - 7:30 AM listing that day's due revisions
     * - 9:30 PM prompting to add new topics studied today
     */
    fun scheduleAll(context: Context, topics: List<Topic>) {
        ensureChannel(context)
        val baseDay = todayCalendar()
        val morningTitle = context.getString(R.string.notif_morning_title)
        val noRevisionText = context.getString(R.string.notif_no_revision)
        val eveningTitle = context.getString(R.string.notif_evening_title)
        val eveningBody = context.getString(R.string.notif_evening_body)

        for (i in 0 until DAYS_AHEAD) {
            val day = addDays(baseDay, i)
            val due = dueOn(topics, day).filter { !it.isDone }
            val morningBody = if (due.isEmpty()) {
                noRevisionText
            } else {
                "Revise: " + due.joinToString(", ") {
                    "${it.topic.subject} - ${it.topic.name} (${it.minutes}m)"
                }
            }

            val morningTime = (day.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 7)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            val eveningTime = (day.clone() as Calendar).apply {
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 30)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            scheduleAt(context, i * 2, morningTitle, morningBody, morningTime)
            scheduleAt(context, i * 2 + 1, eveningTitle, eveningBody, eveningTime)
        }
    }

    fun scheduleTimerEnd(context: Context, seconds: Int, topicName: String) {
        ensureChannel(context)
        val triggerAt = System.currentTimeMillis() + seconds * 1000L
        scheduleAt(
            context = context,
            id = TIMER_ID,
            title = context.getString(R.string.notif_timer_end_title),
            body = topicName,
            triggerAtMillis = triggerAt,
        )
    }

    fun cancelTimer(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val pending = createAlarmPendingIntent(
            context = context,
            id = TIMER_ID,
            title = context.getString(R.string.notif_timer_end_title),
            body = "",
        )
        alarmManager?.cancel(pending)
        val manager = context.getSystemService(NotificationManager::class.java)
        manager?.cancel(TIMER_ID)
    }
}
