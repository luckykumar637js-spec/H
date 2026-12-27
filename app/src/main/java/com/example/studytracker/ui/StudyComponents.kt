package com.example.studytracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.studytracker.R
import com.example.studytracker.data.PW_SLIDER_MAX_MINUTES
import com.example.studytracker.data.PW_SLIDER_STEPS
import com.example.studytracker.data.TARGET_MINUTES
import com.example.studytracker.data.formatCountdown
import com.example.studytracker.data.formatMinutes
import com.example.studytracker.ui.theme.PwVideoColor
import com.example.studytracker.ui.theme.RevisionColor
import com.example.studytracker.ui.theme.SelfStudyColor
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private data class BreakdownPart(
    val label: String,
    val minutes: Int,
    val color: Color,
)

@Composable
fun BreakdownBar(
    pwMinutes: Int,
    revisionMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val selfMinutes = TARGET_MINUTES - pwMinutes - revisionMinutes
    val clampedSelf = selfMinutes.coerceAtLeast(0)

    val parts = listOf(
        BreakdownPart(
            label = stringResource(R.string.label_pw_videos),
            minutes = pwMinutes,
            color = PwVideoColor,
        ),
        BreakdownPart(
            label = stringResource(R.string.label_revision),
            minutes = revisionMinutes,
            color = RevisionColor,
        ),
        BreakdownPart(
            label = stringResource(R.string.label_self_study),
            minutes = clampedSelf,
            color = SelfStudyColor,
        ),
    )

    val barSummary = parts.joinToString(", ") { "${it.label} ${formatMinutes(it.minutes)}" }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .semantics { contentDescription = barSummary }
                .testTag("breakdown_bar"),
        ) {
            parts.forEach { part ->
                if (part.minutes > 0) {
                    Box(
                        modifier = Modifier
                            .weight(part.minutes.toFloat())
                            .fillMaxHeight()
                            .background(part.color),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        parts.forEach { part ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(part.color),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = part.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatMinutes(part.minutes),
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        if (selfMinutes < 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.over_limit_fmt, formatMinutes(-selfMinutes)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("over_limit_warning"),
            )
        }
    }
}

@Composable
fun PwHoursDialog(
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var value by rememberSaveable(initialMinutes) {
        mutableIntStateOf(initialMinutes.coerceIn(0, PW_SLIDER_MAX_MINUTES))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.pw_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = formatMinutes(value),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("pw_hours_value"),
                )
                Spacer(modifier = Modifier.height(12.dp))
                Slider(
                    value = value.toFloat(),
                    onValueChange = { raw ->
                        // Snap to 15-minute increments (48 divisions over 0..720)
                        value = ((raw / 15f).roundToInt() * 15).coerceIn(0, PW_SLIDER_MAX_MINUTES)
                    },
                    valueRange = 0f..PW_SLIDER_MAX_MINUTES.toFloat(),
                    steps = PW_SLIDER_STEPS,
                    colors = SliderDefaults.colors(
                        activeTrackColor = PwVideoColor,
                        thumbColor = PwVideoColor,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pw_hours_slider"),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("pw_later_button"),
            ) {
                Text(stringResource(R.string.later))
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(value) },
                modifier = Modifier.testTag("pw_save_button"),
            ) {
                Text(stringResource(R.string.save_hours))
            }
        },
    )
}

@Composable
fun AddTopicDialog(
    onDismiss: () -> Unit,
    onAdd: (subject: String, name: String) -> Unit,
) {
    var subject by rememberSaveable { mutableStateOf("") }
    var name by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val canSubmit = subject.trim().isNotEmpty() && name.trim().isNotEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.topic_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text(stringResource(R.string.subject_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    keyboardActions = KeyboardActions(
                        onNext = { focusManager.moveFocus(FocusDirection.Down) },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_subject_input"),
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.topic_or_chapter_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) onAdd(subject, name)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("topic_name_input"),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("topic_cancel_button"),
            ) {
                Text(stringResource(R.string.not_yet))
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(subject, name) },
                enabled = canSubmit,
                modifier = Modifier.testTag("topic_add_button"),
            ) {
                Text(stringResource(R.string.add_topic))
            }
        },
    )
}

@Composable
fun RevisionTimerDialog(
    active: ActiveTimer,
    onStop: () -> Unit,
    onComplete: () -> Unit,
) {
    var nowMillis by remember(active.endTimeMillis) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(active.endTimeMillis) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMillis = current
            if (current >= active.endTimeMillis) break
            delay(1000L)
        }
    }

    val secondsLeft = active.secondsLeft(nowMillis)
    val progress = if (active.totalSeconds > 0) {
        (1f - secondsLeft.toFloat() / active.totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
        title = {
            Text(
                text = active.revision.topic.name,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = formatCountdown(secondsLeft),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("timer_countdown_text"),
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = RevisionColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onStop,
                modifier = Modifier.testTag("timer_stop_button"),
            ) {
                Text(stringResource(R.string.stop))
            }
        },
        confirmButton = {
            Button(
                onClick = onComplete,
                modifier = Modifier.testTag("timer_done_button"),
            ) {
                Text(stringResource(R.string.mark_done))
            }
        },
    )
}
