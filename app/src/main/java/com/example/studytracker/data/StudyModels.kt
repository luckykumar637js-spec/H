package com.example.studytracker.data

import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

const val TARGET_MINUTES = 14 * 60
const val PW_SLIDER_MAX_MINUTES = 720
const val PW_SLIDER_STEPS = 47 // 48 divisions across 0..720 (15-min increments)

val REVISION_OFFSETS = listOf(1, 3, 7, 21)
val REVISION_MINUTES = listOf(15, 10, 7, 5)

data class Topic(
    val id: String,
    val subject: String,
    val name: String,
    val added: String,
    val done: Map<String, String> = emptyMap(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("s", subject)
        put("n", name)
        put("a", added)
        put("d", JSONObject().apply {
            done.forEach { (k, v) -> put(k, v) }
        })
    }

    companion object {
        fun fromJson(obj: JSONObject): Topic {
            val doneMap = mutableMapOf<String, String>()
            val doneObj = obj.optJSONObject("d")
            if (doneObj != null) {
                val keys = doneObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    doneMap[key] = doneObj.optString(key, "")
                }
            }
            return Topic(
                id = obj.getString("id"),
                subject = obj.getString("s"),
                name = obj.getString("n"),
                added = obj.getString("a"),
                done = doneMap,
            )
        }
    }
}

data class Revision(
    val topic: Topic,
    val index: Int,
    val due: String,
) {
    val minutes: Int get() = REVISION_MINUTES[index]
    val dayOffset: Int get() = REVISION_OFFSETS[index]
    val isDone: Boolean get() = topic.done.containsKey(index.toString())
    val uniqueKey: String get() = "${topic.id}_$index"
}

/** Calendar-day arithmetic safe across DST transitions. */
fun addDays(base: Calendar, days: Int): Calendar = (base.clone() as Calendar).apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
    add(Calendar.DAY_OF_YEAR, days)
}

fun todayCalendar(): Calendar = Calendar.getInstance().apply {
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

fun dayKey(calendar: Calendar): String = String.format(
    Locale.US,
    "%04d-%02d-%02d",
    calendar.get(Calendar.YEAR),
    calendar.get(Calendar.MONTH) + 1,
    calendar.get(Calendar.DAY_OF_MONTH),
)

fun todayKey(): String = dayKey(todayCalendar())

fun parseDayKey(key: String): Calendar {
    val parts = key.split("-")
    return Calendar.getInstance().apply {
        clear()
        set(
            parts.getOrNull(0)?.toIntOrNull() ?: 1970,
            (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1,
            parts.getOrNull(2)?.toIntOrNull() ?: 1,
            0,
            0,
            0,
        )
        set(Calendar.MILLISECOND, 0)
    }
}

fun formatMinutes(minutes: Int): String =
    if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"

fun formatCountdown(secondsLeft: Int): String {
    val safe = secondsLeft.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

/**
 * Revisions due on [day]: unfinished revisions whose due date is on or before [day]
 * (including overdue ones), plus revisions completed on [day].
 */
fun dueOn(topics: List<Topic>, day: Calendar): List<Revision> {
    val key = dayKey(day)
    val result = mutableListOf<Revision>()
    for (topic in topics) {
        val addedCal = parseDayKey(topic.added)
        for (i in REVISION_OFFSETS.indices) {
            val idxKey = i.toString()
            val dueKey = dayKey(addDays(addedCal, REVISION_OFFSETS[i]))
            val doneDay = topic.done[idxKey]
            if (doneDay == key || (doneDay == null && dueKey <= key)) {
                result.add(Revision(topic = topic, index = i, due = dueKey))
            }
        }
    }
    return result
}
