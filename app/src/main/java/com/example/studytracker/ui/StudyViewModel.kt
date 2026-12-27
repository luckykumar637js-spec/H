package com.example.studytracker.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.studytracker.data.Revision
import com.example.studytracker.data.StudyStore
import com.example.studytracker.data.Topic
import com.example.studytracker.data.dueOn
import com.example.studytracker.data.todayCalendar
import com.example.studytracker.data.todayKey
import com.example.studytracker.notifications.StudyNotifications
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.ceil

data class ActiveTimer(
    val revision: Revision,
    val totalSeconds: Int,
    val endTimeMillis: Long,
) {
    fun secondsLeft(nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = endTimeMillis - nowMillis
        return if (diff > 0L) ceil(diff / 1000.0).toInt() else 0
    }
}

sealed interface StudyDialog {
    data object PwHours : StudyDialog
    data object AddTopic : StudyDialog
    data class Timer(val active: ActiveTimer) : StudyDialog
}

data class StudyUiState(
    val today: String = todayKey(),
    val pwMinutes: Int? = null,
    val topics: List<Topic> = emptyList(),
    val dueRevisions: List<Revision> = emptyList(),
    val addedToday: List<Topic> = emptyList(),
    val totalRevisionMinutes: Int = 0,
    val activeDialog: StudyDialog? = null,
)

class StudyViewModel(application: Application) : AndroidViewModel(application) {
    private val store = StudyStore(application)
    private var pendingTopicPromptAfterPw = false

    private val _uiState = MutableStateFlow(StudyUiState())
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    init {
        refresh(triggerDailyPrompts = true)
    }

    fun onAppResumed() {
        refresh(triggerDailyPrompts = true)
    }

    private fun refresh(triggerDailyPrompts: Boolean) {
        val app = getApplication<Application>()
        val todayCal = todayCalendar()
        val today = todayKey()
        val topics = store.loadTopics()
        val due = dueOn(topics, todayCal)
        val pw = store.pwFor(today)

        StudyNotifications.scheduleAll(app, topics)

        _uiState.update { current ->
            current.copy(
                today = today,
                pwMinutes = pw,
                topics = topics,
                dueRevisions = due,
                addedToday = topics.filter { it.added == today },
                totalRevisionMinutes = due.sumOf { it.minutes },
            )
        }

        if (triggerDailyPrompts && _uiState.value.activeDialog == null) {
            runDailyPrompts()
        }
    }

    private fun runDailyPrompts() {
        val today = _uiState.value.today
        if (store.pwFor(today) == null) {
            pendingTopicPromptAfterPw = !store.askedTopic(today)
            _uiState.update { it.copy(activeDialog = StudyDialog.PwHours) }
        } else if (!store.askedTopic(today)) {
            store.markAsked(today)
            _uiState.update { it.copy(activeDialog = StudyDialog.AddTopic) }
        }
    }

    private fun continuePromptQueueAfterPw() {
        val today = _uiState.value.today
        if (pendingTopicPromptAfterPw && !store.askedTopic(today)) {
            pendingTopicPromptAfterPw = false
            store.markAsked(today)
            _uiState.update { it.copy(activeDialog = StudyDialog.AddTopic) }
        } else {
            pendingTopicPromptAfterPw = false
            _uiState.update { it.copy(activeDialog = null) }
        }
    }

    fun openPwDialog() {
        pendingTopicPromptAfterPw = false
        _uiState.update { it.copy(activeDialog = StudyDialog.PwHours) }
    }

    fun dismissPwDialog() {
        continuePromptQueueAfterPw()
    }

    fun savePwMinutes(minutes: Int) {
        val today = _uiState.value.today
        store.setPw(today, minutes)
        _uiState.update { it.copy(pwMinutes = minutes) }
        continuePromptQueueAfterPw()
    }

    fun openAddTopicDialog() {
        _uiState.update { it.copy(activeDialog = StudyDialog.AddTopic) }
    }

    fun dismissAddTopicDialog() {
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun addTopic(subject: String, name: String) {
        val cleanSubject = subject.trim()
        val cleanName = name.trim()
        if (cleanSubject.isEmpty() || cleanName.isEmpty()) return

        val today = _uiState.value.today
        val newTopic = Topic(
            id = System.nanoTime().toString(),
            subject = cleanSubject,
            name = cleanName,
            added = today,
        )
        val updated = _uiState.value.topics + newTopic
        persistTopics(updated)
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun deleteTopic(topic: Topic) {
        val updated = _uiState.value.topics.filterNot { it.id == topic.id }
        persistTopics(updated)
    }

    fun toggleRevisionDone(revision: Revision, done: Boolean) {
        val today = _uiState.value.today
        val idxKey = revision.index.toString()
        val updated = _uiState.value.topics.map { topic ->
            if (topic.id != revision.topic.id) {
                topic
            } else {
                val newDone = topic.done.toMutableMap()
                if (done) newDone[idxKey] = today else newDone.remove(idxKey)
                topic.copy(done = newDone)
            }
        }
        persistTopics(updated)
    }

    fun startTimer(revision: Revision) {
        val totalSeconds = revision.minutes * 60
        val endMillis = System.currentTimeMillis() + totalSeconds * 1000L
        StudyNotifications.scheduleTimerEnd(
            context = getApplication(),
            seconds = totalSeconds,
            topicName = revision.topic.name,
        )
        _uiState.update {
            it.copy(
                activeDialog = StudyDialog.Timer(
                    ActiveTimer(
                        revision = revision,
                        totalSeconds = totalSeconds,
                        endTimeMillis = endMillis,
                    )
                )
            )
        }
    }

    fun stopTimer() {
        val current = _uiState.value.activeDialog as? StudyDialog.Timer
        if (current != null && current.active.secondsLeft() > 0) {
            StudyNotifications.cancelTimer(getApplication())
        }
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun completeTimer() {
        val current = _uiState.value.activeDialog as? StudyDialog.Timer ?: return
        if (current.active.secondsLeft() > 0) {
            StudyNotifications.cancelTimer(getApplication())
        }
        toggleRevisionDone(current.active.revision, true)
        _uiState.update { it.copy(activeDialog = null) }
    }

    private fun persistTopics(updated: List<Topic>) {
        val app = getApplication<Application>()
        store.saveTopics(updated)
        StudyNotifications.scheduleAll(app, updated)
        val todayCal = todayCalendar()
        val today = todayKey()
        val due = dueOn(updated, todayCal)
        _uiState.update {
            it.copy(
                today = today,
                topics = updated,
                dueRevisions = due,
                addedToday = updated.filter { t -> t.added == today },
                totalRevisionMinutes = due.sumOf { r -> r.minutes },
            )
        }
    }
}
