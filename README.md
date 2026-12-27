# Study Tracker

Native Android app built with Kotlin, Jetpack Compose, and Material 3 for tracking a 14-hour daily study plan and 1-3-7-21 spaced revision schedule.

## Features

- **14-hour daily breakdown**: Visualizes PW (Physics Wallah) video hours, total revision minutes due today, and remaining self-study time, with an over-limit warning if PW + revision exceeds 14 hours.
- **1-3-7-21 spaced revision**: Automatically schedules topic revisions on days 1, 3, 7, and 21 (15, 10, 7, and 5 minutes) and carries overdue revisions forward until marked done.
- **Revision countdown timer**: Wall-clock-based timer dialog with progress bar and a completion notification that stays accurate when backgrounded.
- **Daily prompts & local reminders**: Prompts for PW hours and new topics once per day, stores data locally with `SharedPreferences`, and schedules 14 days of morning (7:30 AM) and evening (9:30 PM) reminders using `AlarmManager`.
- **Reboot persistence**: Automatically reschedules upcoming reminders after device restart or app update.

## Permissions

- `POST_NOTIFICATIONS` (requested at runtime on Android 13+)
- `SCHEDULE_EXACT_ALARM` (falls back gracefully to inexact idle-allowed alarms if not granted)
- `RECEIVE_BOOT_COMPLETED`
- `VIBRATE`
