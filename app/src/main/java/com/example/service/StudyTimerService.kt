package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.BetterLifeApp
import com.example.MainActivity
import com.example.R
import com.example.data.local.entity.StudySessionEntity
import com.example.data.local.entity.StudyTimerMode
import com.example.notifications.NotificationChannels
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

enum class PomodoroPhase(val label: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short break"),
    LONG_BREAK("Long break"),
}

data class StudyTimerState(
    val mode: StudyTimerMode = StudyTimerMode.POMODORO,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val subjectId: Long? = null,
    val subjectName: String = "General",
    val isRunning: Boolean = false,
    val isStarted: Boolean = false,
    val elapsedSeconds: Int = 0,
    val targetSeconds: Int = 25 * 60,
    val focusMinutes: Int = 25,
    val shortBreakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val completedPomodoros: Int = 0,
    val startedAtMillis: Long = 0L,
    val lastSavedMessage: String? = null,
) {
    val displaySeconds: Int
        get() = if (mode == StudyTimerMode.STOPWATCH) {
            elapsedSeconds
        } else {
            (targetSeconds - elapsedSeconds).coerceAtLeast(0)
        }

    val progressFraction: Float
        get() = if (mode == StudyTimerMode.STOPWATCH) {
            ((elapsedSeconds % 3600) / 3600f).coerceIn(0f, 1f)
        } else if (targetSeconds <= 0) {
            0f
        } else {
            (elapsedSeconds.toFloat() / targetSeconds.toFloat()).coerceIn(0f, 1f)
        }
}

class StudyTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickJob: Job? = null
    private var segmentStartRealtimeMs: Long = 0L
    private var accumulatedElapsedSeconds: Int = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val modeName = intent.getStringExtra(EXTRA_MODE)
                val subjectId = if (intent.hasExtra(EXTRA_SUBJECT_ID)) {
                    intent.getLongExtra(EXTRA_SUBJECT_ID, -1L).takeIf { it > 0L }
                } else null
                val subjectName = intent.getStringExtra(EXTRA_SUBJECT_NAME) ?: "General"
                val focusMin = intent.getIntExtra(EXTRA_FOCUS_MIN, _state.value.focusMinutes)
                val shortMin = intent.getIntExtra(EXTRA_SHORT_MIN, _state.value.shortBreakMinutes)
                val longMin = intent.getIntExtra(EXTRA_LONG_MIN, _state.value.longBreakMinutes)
                val phaseName = intent.getStringExtra(EXTRA_PHASE)

                val current = _state.value
                val mode = modeName?.let { runCatching { StudyTimerMode.valueOf(it) }.getOrNull() }
                    ?: current.mode
                val phase = phaseName?.let { runCatching { PomodoroPhase.valueOf(it) }.getOrNull() }
                    ?: current.phase
                val targetSec = targetSecondsFor(phase, focusMin, shortMin, longMin)

                val resuming = current.isStarted &&
                    !current.isRunning &&
                    current.mode == mode &&
                    current.phase == phase

                if (!resuming) {
                    accumulatedElapsedSeconds = 0
                } else {
                    accumulatedElapsedSeconds = current.elapsedSeconds
                }

                segmentStartRealtimeMs = SystemClock.elapsedRealtime()
                _state.update {
                    it.copy(
                        mode = mode,
                        phase = phase,
                        subjectId = subjectId,
                        subjectName = subjectName,
                        focusMinutes = focusMin,
                        shortBreakMinutes = shortMin,
                        longBreakMinutes = longMin,
                        targetSeconds = targetSec,
                        elapsedSeconds = accumulatedElapsedSeconds,
                        isRunning = true,
                        isStarted = true,
                        startedAtMillis = if (resuming && it.startedAtMillis > 0L) {
                            it.startedAtMillis
                        } else {
                            System.currentTimeMillis()
                        },
                        lastSavedMessage = null,
                    )
                }
                startForegroundSafe(buildNotification(_state.value))
                startTickLoop()
            }

            ACTION_PAUSE -> {
                if (_state.value.isRunning) {
                    val delta = ((SystemClock.elapsedRealtime() - segmentStartRealtimeMs) / 1000L).toInt()
                    accumulatedElapsedSeconds += delta.coerceAtLeast(0)
                    tickJob?.cancel()
                    _state.update {
                        it.copy(
                            isRunning = false,
                            elapsedSeconds = accumulatedElapsedSeconds,
                        )
                    }
                    updateNotification(_state.value)
                }
            }

            ACTION_RESUME -> {
                if (_state.value.isStarted && !_state.value.isRunning) {
                    accumulatedElapsedSeconds = _state.value.elapsedSeconds
                    segmentStartRealtimeMs = SystemClock.elapsedRealtime()
                    _state.update { it.copy(isRunning = true, lastSavedMessage = null) }
                    startForegroundSafe(buildNotification(_state.value))
                    startTickLoop()
                }
            }

            ACTION_SAVE_AND_STOP -> {
                val snapshot = computeCurrentSnapshot()
                if (snapshot.isStarted && snapshot.elapsedSeconds > 0 &&
                    (snapshot.mode == StudyTimerMode.STOPWATCH || snapshot.phase == PomodoroPhase.FOCUS)
                ) {
                    saveSessionToDb(
                        subjectId = snapshot.subjectId,
                        subjectName = snapshot.subjectName,
                        mode = snapshot.mode,
                        durationSeconds = snapshot.elapsedSeconds,
                        startedAt = snapshot.startedAtMillis,
                    )
                }
                stopAndReset(savedSeconds = if (snapshot.elapsedSeconds > 0) snapshot.elapsedSeconds else null)
            }

            ACTION_RESET -> {
                stopAndReset(savedSeconds = null)
            }
        }
        return START_NOT_STICKY
    }

    private fun computeCurrentSnapshot(): StudyTimerState {
        val current = _state.value
        if (!current.isRunning) return current
        val delta = ((SystemClock.elapsedRealtime() - segmentStartRealtimeMs) / 1000L).toInt()
        val total = accumulatedElapsedSeconds + delta.coerceAtLeast(0)
        return current.copy(elapsedSeconds = total)
    }

    private fun startTickLoop() {
        tickJob?.cancel()
        tickJob = serviceScope.launch {
            while (_state.value.isRunning) {
                delay(500L)
                val delta = ((SystemClock.elapsedRealtime() - segmentStartRealtimeMs) / 1000L).toInt()
                val elapsed = accumulatedElapsedSeconds + delta.coerceAtLeast(0)
                val current = _state.value

                if (current.mode == StudyTimerMode.POMODORO && elapsed >= current.targetSeconds) {
                    onPomodoroPhaseComplete(current.copy(elapsedSeconds = current.targetSeconds))
                    break
                } else if (elapsed != current.elapsedSeconds) {
                    val updated = current.copy(elapsedSeconds = elapsed)
                    _state.value = updated
                    updateNotification(updated)
                }
            }
        }
    }

    private fun onPomodoroPhaseComplete(snapshot: StudyTimerState) {
        tickJob?.cancel()
        val completedCount = if (snapshot.phase == PomodoroPhase.FOCUS) {
            saveSessionToDb(
                subjectId = snapshot.subjectId,
                subjectName = snapshot.subjectName,
                mode = StudyTimerMode.POMODORO,
                durationSeconds = snapshot.targetSeconds,
                startedAt = snapshot.startedAtMillis,
            )
            snapshot.completedPomodoros + 1
        } else {
            snapshot.completedPomodoros
        }

        val nextPhase = when (snapshot.phase) {
            PomodoroPhase.FOCUS -> {
                if (completedCount % 4 == 0) PomodoroPhase.LONG_BREAK else PomodoroPhase.SHORT_BREAK
            }
            PomodoroPhase.SHORT_BREAK, PomodoroPhase.LONG_BREAK -> PomodoroPhase.FOCUS
        }

        val nextTarget = targetSecondsFor(
            nextPhase,
            snapshot.focusMinutes,
            snapshot.shortBreakMinutes,
            snapshot.longBreakMinutes,
        )

        postCompletionAlert(
            title = if (snapshot.phase == PomodoroPhase.FOCUS) "Focus session complete!" else "Break finished!",
            body = "Next up: ${nextPhase.label} (${snapshot.subjectName})",
        )

        accumulatedElapsedSeconds = 0
        _state.update {
            it.copy(
                phase = nextPhase,
                targetSeconds = nextTarget,
                elapsedSeconds = 0,
                isRunning = false,
                isStarted = false,
                completedPomodoros = completedCount,
                lastSavedMessage = if (snapshot.phase == PomodoroPhase.FOCUS) {
                    "Saved ${formatDurationShort(snapshot.targetSeconds)} for ${snapshot.subjectName}"
                } else {
                    "Break complete — ready to focus"
                },
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun stopAndReset(savedSeconds: Int?) {
        tickJob?.cancel()
        accumulatedElapsedSeconds = 0
        val current = _state.value
        val target = targetSecondsFor(
            current.phase,
            current.focusMinutes,
            current.shortBreakMinutes,
            current.longBreakMinutes,
        )
        val shouldShowSaved = savedSeconds != null &&
            savedSeconds > 0 &&
            (current.mode == StudyTimerMode.STOPWATCH || current.phase == PomodoroPhase.FOCUS)
        _state.update {
            it.copy(
                isRunning = false,
                isStarted = false,
                elapsedSeconds = 0,
                targetSeconds = target,
                startedAtMillis = 0L,
                lastSavedMessage = if (shouldShowSaved) {
                    "Saved ${formatDurationShort(savedSeconds)} for ${current.subjectName}"
                } else {
                    null
                },
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun saveSessionToDb(
        subjectId: Long?,
        subjectName: String,
        mode: StudyTimerMode,
        durationSeconds: Int,
        startedAt: Long,
    ) {
        val app = application as? BetterLifeApp ?: return
        val endedAt = System.currentTimeMillis()
        val safeStartedAt = if (startedAt > 0L) startedAt else endedAt - (durationSeconds * 1000L)
        val session = StudySessionEntity(
            subjectId = subjectId,
            subjectNameSnapshot = subjectName.ifBlank { "General" },
            mode = mode.name,
            durationSeconds = durationSeconds,
            startedAt = safeStartedAt,
            endedAt = endedAt,
            dateKey = DateUtils.formatDateKey(endedAt),
        )
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            app.repository.studyDao.insertStudySession(session)
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(state: StudyTimerState) {
        if (!hasNotificationPermission(this)) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(state))
    }

    private fun postCompletionAlert(title: String, body: String) {
        if (!hasNotificationPermission(this)) return
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            ALERT_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, NotificationChannels.STUDY_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_better_life)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(ALERT_NOTIFICATION_ID, notification)
    }

    private fun buildNotification(state: StudyTimerState): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val toggleActionIntent = Intent(this, StudyTimerService::class.java).apply {
            action = if (state.isRunning) ACTION_PAUSE else ACTION_RESUME
        }
        val togglePi = PendingIntent.getService(
            this,
            1,
            toggleActionIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, StudyTimerService::class.java).apply {
            action = ACTION_SAVE_AND_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            2,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val modeTitle = if (state.mode == StudyTimerMode.STOPWATCH) {
            "Stopwatch · ${state.subjectName}"
        } else {
            "${state.phase.label} · ${state.subjectName}"
        }

        val timeText = formatClock(state.displaySeconds)
        val statusText = if (state.isRunning) timeText else "$timeText (Paused)"

        return NotificationCompat.Builder(this, NotificationChannels.STUDY_TIMER)
            .setSmallIcon(R.drawable.ic_stat_better_life)
            .setContentTitle(modeTitle)
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(contentIntent)
            .addAction(
                0,
                if (state.isRunning) "Pause" else "Resume",
                togglePi,
            )
            .addAction(0, "Save & Stop", stopPi)
            .build()
    }

    override fun onDestroy() {
        tickJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val ALERT_NOTIFICATION_ID = 1002

        const val ACTION_START = "com.example.timer.START"
        const val ACTION_PAUSE = "com.example.timer.PAUSE"
        const val ACTION_RESUME = "com.example.timer.RESUME"
        const val ACTION_SAVE_AND_STOP = "com.example.timer.SAVE_STOP"
        const val ACTION_RESET = "com.example.timer.RESET"

        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_PHASE = "extra_phase"
        const val EXTRA_SUBJECT_ID = "extra_subject_id"
        const val EXTRA_SUBJECT_NAME = "extra_subject_name"
        const val EXTRA_FOCUS_MIN = "extra_focus_min"
        const val EXTRA_SHORT_MIN = "extra_short_min"
        const val EXTRA_LONG_MIN = "extra_long_min"

        private val _state = MutableStateFlow(StudyTimerState())
        val state: StateFlow<StudyTimerState> = _state.asStateFlow()

        fun targetSecondsFor(
            phase: PomodoroPhase,
            focusMin: Int,
            shortMin: Int,
            longMin: Int,
        ): Int = when (phase) {
            PomodoroPhase.FOCUS -> focusMin * 60
            PomodoroPhase.SHORT_BREAK -> shortMin * 60
            PomodoroPhase.LONG_BREAK -> longMin * 60
        }

        fun configureIdle(
            mode: StudyTimerMode? = null,
            phase: PomodoroPhase? = null,
            subjectId: Long? = _state.value.subjectId,
            subjectName: String? = null,
            focusMin: Int? = null,
            shortMin: Int? = null,
            longMin: Int? = null,
        ) {
            if (_state.value.isStarted) return
            _state.update { current ->
                val newMode = mode ?: current.mode
                val newPhase = phase ?: current.phase
                val newFocus = (focusMin ?: current.focusMinutes).coerceIn(1, 180)
                val newShort = (shortMin ?: current.shortBreakMinutes).coerceIn(1, 60)
                val newLong = (longMin ?: current.longBreakMinutes).coerceIn(1, 90)
                current.copy(
                    mode = newMode,
                    phase = newPhase,
                    subjectId = subjectId,
                    subjectName = subjectName ?: current.subjectName,
                    focusMinutes = newFocus,
                    shortBreakMinutes = newShort,
                    longBreakMinutes = newLong,
                    targetSeconds = targetSecondsFor(newPhase, newFocus, newShort, newLong),
                    elapsedSeconds = 0,
                )
            }
        }

        fun clearSavedMessage() {
            _state.update { it.copy(lastSavedMessage = null) }
        }

        fun start(context: Context) {
            val s = _state.value
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MODE, s.mode.name)
                putExtra(EXTRA_PHASE, s.phase.name)
                s.subjectId?.let { putExtra(EXTRA_SUBJECT_ID, it) }
                putExtra(EXTRA_SUBJECT_NAME, s.subjectName)
                putExtra(EXTRA_FOCUS_MIN, s.focusMinutes)
                putExtra(EXTRA_SHORT_MIN, s.shortBreakMinutes)
                putExtra(EXTRA_LONG_MIN, s.longBreakMinutes)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_PAUSE
            }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_RESUME
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun saveAndStop(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_SAVE_AND_STOP
            }
            context.startService(intent)
        }

        fun reset(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_RESET
            }
            context.startService(intent)
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun formatClock(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val hours = safe / 3600
            val minutes = (safe % 3600) / 60
            val seconds = safe % 60
            return if (hours > 0) {
                String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
            }
        }

        fun formatDurationShort(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val hours = safe / 3600
            val minutes = (safe % 3600) / 60
            val seconds = safe % 60
            return when {
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m ${seconds}s"
                else -> "${seconds}s"
            }
        }
    }
}
