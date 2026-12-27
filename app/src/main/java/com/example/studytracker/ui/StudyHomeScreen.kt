package com.example.studytracker.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.studytracker.R
import com.example.studytracker.data.Revision
import com.example.studytracker.data.Topic
import com.example.studytracker.data.formatMinutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHomeScreen(
    state: StudyUiState,
    onOpenPwDialog: () -> Unit,
    onOpenAddTopicDialog: () -> Unit,
    onToggleRevision: (Revision, Boolean) -> Unit,
    onStartTimer: (Revision) -> Unit,
    onDeleteTopic: (Topic) -> Unit,
    onDismissPwDialog: () -> Unit,
    onSavePwMinutes: (Int) -> Unit,
    onDismissAddTopicDialog: () -> Unit,
    onAddTopic: (String, String) -> Unit,
    onStopTimer: () -> Unit,
    onCompleteTimer: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.plan_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenAddTopicDialog,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                    )
                },
                text = { Text(stringResource(R.string.add_topic)) },
                modifier = Modifier.testTag("add_topic_fab"),
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = 96.dp,
                ),
            ) {
                item(key = "breakdown") {
                    BreakdownBar(
                        pwMinutes = state.pwMinutes ?: 0,
                        revisionMinutes = state.totalRevisionMinutes,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                item(key = "pw_button") {
                    val pwLabel = if (state.pwMinutes == null) {
                        stringResource(R.string.set_pw_hours_today)
                    } else {
                        stringResource(R.string.pw_today_fmt, formatMinutes(state.pwMinutes))
                    }
                    OutlinedButton(
                        onClick = onOpenPwDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("set_pw_hours_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PlayCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = pwLabel)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                item(key = "revision_header") {
                    Text(
                        text = stringResource(
                            R.string.total_revision_today_fmt,
                            formatMinutes(state.totalRevisionMinutes),
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("total_revision_header"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (state.dueRevisions.isEmpty()) {
                    item(key = "revision_empty") {
                        Text(
                            text = stringResource(R.string.nothing_due_today),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                } else {
                    items(
                        items = state.dueRevisions,
                        key = { it.uniqueKey },
                    ) { revision ->
                        RevisionRow(
                            revision = revision,
                            today = state.today,
                            onToggle = { done -> onToggleRevision(revision, done) },
                            onStartTimer = { onStartTimer(revision) },
                        )
                    }
                }

                item(key = "studied_header") {
                    Spacer(modifier = Modifier.height(24.dp))
                    Text(
                        text = stringResource(R.string.studied_today),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("studied_today_header"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (state.addedToday.isEmpty()) {
                    item(key = "studied_empty") {
                        Text(
                            text = stringResource(R.string.empty_studied_today),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                } else {
                    items(
                        items = state.addedToday,
                        key = { "today_${it.id}" },
                    ) { topic ->
                        StudiedTopicRow(
                            topic = topic,
                            onDelete = { onDeleteTopic(topic) },
                        )
                    }
                }
            }
        }
    }

    when (val dialog = state.activeDialog) {
        StudyDialog.PwHours -> {
            PwHoursDialog(
                initialMinutes = state.pwMinutes ?: 0,
                onDismiss = onDismissPwDialog,
                onSave = onSavePwMinutes,
            )
        }
        StudyDialog.AddTopic -> {
            AddTopicDialog(
                onDismiss = onDismissAddTopicDialog,
                onAdd = onAddTopic,
            )
        }
        is StudyDialog.Timer -> {
            RevisionTimerDialog(
                active = dialog.active,
                onStop = onStopTimer,
                onComplete = onCompleteTimer,
            )
        }
        null -> Unit
    }
}

@Composable
private fun RevisionRow(
    revision: Revision,
    today: String,
    onToggle: (Boolean) -> Unit,
    onStartTimer: () -> Unit,
) {
    val isOverdue = revision.due < today
    val subtitle = if (isOverdue) {
        stringResource(R.string.revision_subtitle_overdue_fmt, revision.dayOffset, revision.minutes)
    } else {
        stringResource(R.string.revision_subtitle_fmt, revision.dayOffset, revision.minutes)
    }
    val itemTitle = stringResource(R.string.topic_item_fmt, revision.topic.subject, revision.topic.name)
    val checkDesc = stringResource(R.string.mark_revision_done)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("revision_row_${revision.uniqueKey}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Checkbox(
                checked = revision.isDone,
                onCheckedChange = onToggle,
                modifier = Modifier
                    .semantics { contentDescription = "$checkDesc: $itemTitle" }
                    .testTag("revision_checkbox_${revision.uniqueKey}"),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = itemTitle,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        textDecoration = if (revision.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (revision.isDone) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isOverdue && !revision.isDone) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(
                onClick = onStartTimer,
                enabled = !revision.isDone,
                modifier = Modifier.testTag("start_timer_button_${revision.uniqueKey}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Timer,
                    contentDescription = stringResource(R.string.start_timer),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}

@Composable
private fun StudiedTopicRow(
    topic: Topic,
    onDelete: () -> Unit,
) {
    val itemTitle = stringResource(R.string.topic_item_fmt, topic.subject, topic.name)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("studied_topic_row_${topic.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = itemTitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_topic_button_${topic.id}"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.delete_topic),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    }
}
