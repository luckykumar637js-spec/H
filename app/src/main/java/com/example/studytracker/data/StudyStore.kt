package com.example.studytracker.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray

class StudyStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadTopics(): List<Topic> {
        val raw = prefs.getString(KEY_TOPICS, "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(Topic.fromJson(obj))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTopics(topics: List<Topic>) {
        val arr = JSONArray()
        topics.forEach { arr.put(it.toJson()) }
        prefs.edit().putString(KEY_TOPICS, arr.toString()).apply()
    }

    fun pwFor(day: String): Int? {
        val key = "$KEY_PW_PREFIX$day"
        return if (prefs.contains(key)) prefs.getInt(key, 0) else null
    }

    fun setPw(day: String, minutes: Int) {
        prefs.edit().putInt("$KEY_PW_PREFIX$day", minutes).apply()
    }

    fun askedTopic(day: String): Boolean =
        prefs.getString(KEY_ASKED, null) == day

    fun markAsked(day: String) {
        prefs.edit().putString(KEY_ASKED, day).apply()
    }

    companion object {
        private const val PREFS_NAME = "study_tracker_prefs"
        private const val KEY_TOPICS = "topics"
        private const val KEY_PW_PREFIX = "pw_"
        private const val KEY_ASKED = "asked"
    }
}
