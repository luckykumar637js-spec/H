package com.example.studytracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.studytracker.data.StudyStore

class StudyBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val store = StudyStore(context)
            StudyNotifications.scheduleAll(context, store.loadTopics())
        }
    }
}
