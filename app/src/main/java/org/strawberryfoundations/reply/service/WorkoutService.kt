package org.strawberryfoundations.reply.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.MainActivity
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.util.formatDuration
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.sync.AutoSyncManager

class WorkoutService : Service() {
    private val binder = WorkoutBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    private var timerJob: Job? = null
    private var restTimerJob: Job? = null

    private var accumulatedElapsedMs: Long = 0L
    private var activeSegmentStartMs: Long = 0L
    private var restEndElapsedRealtimeMs: Long = 0L

    private val _currentSession = MutableStateFlow<WorkoutSession?>(null)
    val currentSession: StateFlow<WorkoutSession?> = _currentSession.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimeRemaining = MutableStateFlow(0)
    val restTimeRemaining: StateFlow<Int> = _restTimeRemaining.asStateFlow()

    private var currentExercise: Exercise? = null

    private lateinit var database: AppDatabase
    private lateinit var notificationManager: NotificationManager

    companion object {
        const val CHANNEL_ID = "workout_service_channel"
        const val REST_ALERT_CHANNEL_ID = "workout_rest_alert_channel"
        const val NOTIFICATION_ID = 1001
        const val REST_ALERT_NOTIFICATION_ID = 1002

        const val ACTION_START_SESSION = "action_start_session"
        const val ACTION_PAUSE_SESSION = "action_pause_session"
        const val ACTION_RESUME_SESSION = "action_resume_session"
        const val ACTION_COMPLETE_SET = "action_complete_set"
        const val ACTION_START_REST = "action_start_rest"
        const val ACTION_ADD_REST = "action_add_rest"
        const val ACTION_SKIP_REST = "action_skip_rest"
        const val ACTION_STOP_SESSION = "action_stop_session"

        const val EXTRA_SESSION_ID = "extra_session_id"
        const val EXTRA_EXERCISE_ID = "extra_exercise_id"
        const val EXTRA_WEIGHT = "extra_weight"
        const val EXTRA_REPS = "extra_reps"
        const val EXTRA_REST_SECONDS = "extra_rest_seconds"
        const val EXTRA_PLAN_ID = "extra_plan_id"
        const val EXTRA_TOTAL_SETS = "extra_total_sets"

        private const val DEFAULT_REST_TIME = 90

        @Volatile
        var onSessionFinishedCallback: ((android.content.Context) -> Unit)? = null
    }

    inner class WorkoutBinder : Binder() {
        fun getService(): WorkoutService = this@WorkoutService
    }

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(applicationContext)
        notificationManager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels()

        serviceScope.launch {
            val activeSession = database.workoutSessionDao().getActiveSession().firstOrNull()
            if (activeSession != null) {
                _currentSession.value = activeSession
                accumulatedElapsedMs = activeSession.elapsedSeconds * 1000L
                _elapsedSeconds.value = activeSession.elapsedSeconds

                currentExercise = database.trainingDao().getById(activeSession.exerciseId)

                startForegroundSpecialUse(buildNotification())

                if (activeSession.status == SessionStatus.ACTIVE) {
                    activeSegmentStartMs = SystemClock.elapsedRealtime()
                    startTimer()
                }
                if (activeSession.isResting && activeSession.restTimerSeconds > 0) {
                    restEndElapsedRealtimeMs =
                        SystemClock.elapsedRealtime() + activeSession.restTimerSeconds * 1000L
                    _restTimeRemaining.value = activeSession.restTimerSeconds
                    startRestTimer()
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SESSION -> {
                val exerciseId = intent.getLongExtra(EXTRA_EXERCISE_ID, -1L)
                val weight = intent.getDoubleExtra(EXTRA_WEIGHT, 0.0)
                val planIdRaw = intent.getLongExtra(EXTRA_PLAN_ID, -1L)
                val planId = if (planIdRaw > 0L) planIdRaw else null
                val totalSetsRaw = intent.getIntExtra(EXTRA_TOTAL_SETS, -1)
                val totalSets = if (totalSetsRaw > 0) totalSetsRaw else null
                if (exerciseId != -1L) {
                    serviceScope.launch { startNewSession(exerciseId, weight, planId, totalSets) }
                }
            }
            ACTION_PAUSE_SESSION -> pauseSession()
            ACTION_RESUME_SESSION -> resumeSession()
            ACTION_COMPLETE_SET -> {
                val reps = intent.getIntExtra(EXTRA_REPS, 0)
                if (reps > 0) {
                    completeSet(reps)
                }
            }
            ACTION_START_REST -> {
                val restSeconds = intent.getIntExtra(EXTRA_REST_SECONDS, DEFAULT_REST_TIME)
                startRest(restSeconds)
            }
            ACTION_ADD_REST -> {
                val extra = intent.getIntExtra(EXTRA_REST_SECONDS, 15)
                addRestTime(extra)
            }
            ACTION_SKIP_REST -> skipRest()
            ACTION_STOP_SESSION -> stopSession()
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        super.onDestroy()
        timerJob?.cancel()
        restTimerJob?.cancel()
        serviceScope.cancel()
    }

    private fun startForegroundSpecialUse(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannels() {
        val ongoingChannel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.workout),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shows active workout session"
            setShowBadge(false)
        }
        val restAlertChannel = NotificationChannel(
            REST_ALERT_CHANNEL_ID,
            getString(R.string.rest_finished_title),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a rest timer completes"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
        }
        notificationManager.createNotificationChannel(ongoingChannel)
        notificationManager.createNotificationChannel(restAlertChannel)
    }

    private suspend fun startNewSession(
        exerciseId: Long,
        weight: Double,
        planId: Long? = null,
        totalSets: Int? = null
    ) {
        // Gracefully finalize an in-memory session if one is currently running (e.g., routine transition)
        _currentSession.value?.let { previous ->
            val finalElapsed = computeCurrentElapsedSeconds()
            val finalStatus = if (previous.setsCompleted > 0) {
                SessionStatus.COMPLETED
            } else {
                SessionStatus.CANCELLED
            }
            val now = System.currentTimeMillis()
            database.workoutSessionDao().update(
                previous.copy(
                    status = finalStatus,
                    endedAt = now,
                    elapsedSeconds = finalElapsed,
                    isResting = false,
                    restTimerSeconds = 0,
                    updatedAt = now
                )
            )
            if (finalStatus == SessionStatus.COMPLETED) {
                maybeAutoUpdateExerciseWeight(previous, now)
            }
        }

        // Cancel any lingering active sessions in DB
        database.workoutSessionDao().cancelAllActiveSessions()
        timerJob?.cancel()
        restTimerJob?.cancel()
        _restTimeRemaining.value = 0
        restEndElapsedRealtimeMs = 0L
        notificationManager.cancel(REST_ALERT_NOTIFICATION_ID)

        val session = WorkoutSession(
            exerciseId = exerciseId,
            currentWeight = weight,
            startedAt = System.currentTimeMillis(),
            status = SessionStatus.ACTIVE,
            planId = planId,
            totalSets = totalSets
        )

        val sessionId = database.workoutSessionDao().insert(session)
        val insertedSession = database.workoutSessionDao().getSessionByIdOnce(sessionId)

        if (insertedSession != null) {
            _currentSession.value = insertedSession
            accumulatedElapsedMs = 0L
            activeSegmentStartMs = SystemClock.elapsedRealtime()
            _elapsedSeconds.value = 0L

            currentExercise = database.trainingDao().getById(exerciseId)

            startTimer()
            startForegroundSpecialUse(buildNotification())
        }
    }

    private fun computeCurrentElapsedSeconds(): Long {
        val session = _currentSession.value
        val runningDelta = if (session?.status == SessionStatus.ACTIVE && activeSegmentStartMs > 0L) {
            (SystemClock.elapsedRealtime() - activeSegmentStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return (accumulatedElapsedMs + runningDelta) / 1000L
    }

    private fun pauseSession() {
        val session = _currentSession.value ?: return
        if (session.status != SessionStatus.ACTIVE) return

        val nowElapsed = SystemClock.elapsedRealtime()
        if (activeSegmentStartMs > 0L) {
            accumulatedElapsedMs += (nowElapsed - activeSegmentStartMs).coerceAtLeast(0L)
        }
        activeSegmentStartMs = 0L
        val elapsedSec = accumulatedElapsedMs / 1000L
        _elapsedSeconds.value = elapsedSec
        timerJob?.cancel()

        serviceScope.launch {
            val updated = session.copy(
                status = SessionStatus.PAUSED,
                elapsedSeconds = elapsedSec,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    private fun resumeSession() {
        val session = _currentSession.value ?: return
        if (session.status == SessionStatus.ACTIVE) return

        activeSegmentStartMs = SystemClock.elapsedRealtime()

        serviceScope.launch {
            val updated = session.copy(
                status = SessionStatus.ACTIVE,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            startTimer()
            updateNotification()
        }
    }

    fun completeSet(
        reps: Int,
        setType: SetType = SetType.WORKING,
        rpe: Int? = null,
        durationSeconds: Int? = null,
        distanceMeters: Double? = null
    ) {
        val session = _currentSession.value ?: return

        serviceScope.launch {
            val setsHistory = WorkoutSetJson.decode(session.setsHistory).toMutableList()
            val newSet = WorkoutSet(
                setNumber = setsHistory.size + 1,
                weight = session.currentWeight,
                reps = reps,
                timestamp = System.currentTimeMillis(),
                setType = setType,
                rpe = rpe?.coerceIn(1, 10),
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters
            )
            setsHistory.add(newSet)

            val updated = session.copy(
                setsCompleted = setsHistory.size,
                setsHistory = WorkoutSetJson.encode(setsHistory),
                updatedAt = System.currentTimeMillis()
            )

            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    fun editSet(
        setNumber: Int,
        weight: Double,
        reps: Int,
        setType: SetType = SetType.WORKING,
        rpe: Int? = null,
        durationSeconds: Int? = null,
        distanceMeters: Double? = null
    ) {
        val session = _currentSession.value ?: return

        serviceScope.launch {
            val setsHistory = WorkoutSetJson.decode(session.setsHistory).toMutableList()
            val idx = setsHistory.indexOfFirst { it.setNumber == setNumber }
            if (idx == -1) return@launch

            setsHistory[idx] = setsHistory[idx].copy(
                weight = weight.coerceAtLeast(0.0),
                reps = reps.coerceAtLeast(0),
                setType = setType,
                rpe = rpe?.coerceIn(1, 10),
                durationSeconds = durationSeconds,
                distanceMeters = distanceMeters
            )

            val updated = session.copy(
                setsCompleted = setsHistory.size,
                setsHistory = WorkoutSetJson.encode(setsHistory),
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    fun updateNotes(notes: String) {
        val session = _currentSession.value ?: return

        serviceScope.launch {
            val updated = session.copy(
                notes = notes,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
        }
    }

    fun startRest(seconds: Int = DEFAULT_REST_TIME) {
        val session = _currentSession.value ?: return
        val clamped = seconds.coerceAtLeast(1)
        restEndElapsedRealtimeMs = SystemClock.elapsedRealtime() + clamped * 1000L
        _restTimeRemaining.value = clamped
        notificationManager.cancel(REST_ALERT_NOTIFICATION_ID)

        serviceScope.launch {
            val updated = session.copy(
                isResting = true,
                restTimerSeconds = clamped,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            startRestTimer()
            updateNotification()
        }
    }

    fun addRestTime(extraSeconds: Int = 15) {
        val session = _currentSession.value ?: return
        val now = SystemClock.elapsedRealtime()
        val currentRemainingMs = (restEndElapsedRealtimeMs - now).coerceAtLeast(0L)
        val newRemainingMs = (currentRemainingMs + extraSeconds * 1000L).coerceAtLeast(0L)
        val newRemainingSec = ((newRemainingMs + 999L) / 1000L).toInt()

        restEndElapsedRealtimeMs = now + newRemainingMs
        _restTimeRemaining.value = newRemainingSec

        serviceScope.launch {
            val updated = session.copy(
                isResting = newRemainingSec > 0,
                restTimerSeconds = maxOf(session.restTimerSeconds, newRemainingSec),
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            if (newRemainingSec > 0 && restTimerJob?.isActive != true) {
                startRestTimer()
            }
            updateNotification()
        }
    }

    fun skipRest() {
        val session = _currentSession.value ?: return
        restTimerJob?.cancel()
        restEndElapsedRealtimeMs = 0L
        _restTimeRemaining.value = 0
        notificationManager.cancel(REST_ALERT_NOTIFICATION_ID)

        serviceScope.launch {
            val updated = session.copy(
                isResting = false,
                restTimerSeconds = 0,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    fun removeSet(setNumber: Int) {
        val session = _currentSession.value ?: return

        serviceScope.launch {
            val setsHistory = WorkoutSetJson.decode(session.setsHistory).toMutableList()
            val removed = setsHistory.removeAll { it.setNumber == setNumber }
            if (!removed) return@launch

            val renumbered = setsHistory.mapIndexed { index, set ->
                set.copy(setNumber = index + 1)
            }

            val updated = session.copy(
                setsCompleted = renumbered.size,
                setsHistory = WorkoutSetJson.encode(renumbered),
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    fun updateWeight(newWeight: Double) {
        val session = _currentSession.value ?: return

        serviceScope.launch {
            val updated = session.copy(
                currentWeight = newWeight,
                updatedAt = System.currentTimeMillis()
            )
            database.workoutSessionDao().update(updated)
            _currentSession.value = updated
            updateNotification()
        }
    }

    private fun stopSession() {
        val session = _currentSession.value ?: return
        val finalElapsed = computeCurrentElapsedSeconds()

        timerJob?.cancel()
        restTimerJob?.cancel()
        restEndElapsedRealtimeMs = 0L
        _restTimeRemaining.value = 0
        notificationManager.cancel(REST_ALERT_NOTIFICATION_ID)

        serviceScope.launch {
            val finalStatus = if (session.setsCompleted > 0) {
                SessionStatus.COMPLETED
            } else {
                SessionStatus.CANCELLED
            }
            val now = System.currentTimeMillis()
            val updated = session.copy(
                status = finalStatus,
                endedAt = now,
                elapsedSeconds = finalElapsed,
                isResting = false,
                restTimerSeconds = 0,
                updatedAt = now
            )
            database.workoutSessionDao().update(updated)

            // Optionally persist last used weight back to Exercise
            if (finalStatus == SessionStatus.COMPLETED) {
                maybeAutoUpdateExerciseWeight(session, now)
            }

            _currentSession.value = null
            _elapsedSeconds.value = 0L
            accumulatedElapsedMs = 0L
            activeSegmentStartMs = 0L

            // Trigger auto-sync & Glance widget refresh
            AutoSyncManager.scheduleSync(applicationContext)
            onSessionFinishedCallback?.invoke(applicationContext)

            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private suspend fun maybeAutoUpdateExerciseWeight(session: WorkoutSession, now: Long) {
        val settings = runCatching {
            SettingsDataStore(applicationContext).settingsFlow.first()
        }.getOrNull()
        if (settings?.autoUpdateExerciseWeight == true) {
            val ex = database.trainingDao().getById(session.exerciseId)
            if (ex != null && ex.weight != session.currentWeight) {
                database.trainingDao().updateWeight(
                    id = ex.id,
                    weight = session.currentWeight,
                    updatedAt = now
                )
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var lastPersistSec = -1L
            while (isActive && _currentSession.value?.status == SessionStatus.ACTIVE) {
                val elapsed = computeCurrentElapsedSeconds()
                _elapsedSeconds.value = elapsed

                if (elapsed > 0L && elapsed % 10 == 0L && elapsed != lastPersistSec) {
                    lastPersistSec = elapsed
                    _currentSession.value?.let { session ->
                        val updated = session.copy(
                            elapsedSeconds = elapsed,
                            updatedAt = System.currentTimeMillis()
                        )
                        database.workoutSessionDao().update(updated)
                        _currentSession.value = updated
                    }
                }

                updateNotification()
                delay(1000L)
            }
        }
    }

    private fun startRestTimer() {
        restTimerJob?.cancel()
        restTimerJob = serviceScope.launch {
            while (isActive) {
                val remainingMs = restEndElapsedRealtimeMs - SystemClock.elapsedRealtime()
                val remainingSec = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)
                _restTimeRemaining.value = remainingSec
                updateNotification()

                if (remainingSec <= 0) {
                    restEndElapsedRealtimeMs = 0L
                    _currentSession.value?.let { session ->
                        val updated = session.copy(
                            isResting = false,
                            restTimerSeconds = 0,
                            updatedAt = System.currentTimeMillis()
                        )
                        database.workoutSessionDao().update(updated)
                        _currentSession.value = updated
                    }
                    notifyRestFinished()
                    updateNotification()
                    break
                }
                delay(500L)
            }
        }
    }

    private fun notifyRestFinished() {
        runCatching {
            val vm = getSystemService(VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0L, 220L, 110L, 220L), -1)
            )
        }

        val session = _currentSession.value ?: return
        val exerciseName = currentExercise?.name ?: getString(R.string.workout)
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_EXERCISE_ID, session.exerciseId)
            putExtra(EXTRA_SESSION_ID, session.id)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            102,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alert = NotificationCompat.Builder(this, REST_ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(getString(R.string.rest_finished_title))
            .setContentText(getString(R.string.rest_finished_body, exerciseName))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(REST_ALERT_NOTIFICATION_ID, alert)
    }

    private fun buildServiceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, WorkoutService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildNotification(): Notification {
        val session = _currentSession.value
        val timeString = formatDuration(_elapsedSeconds.value)

        val restInfo = if (session?.isResting == true && _restTimeRemaining.value > 0) {
            " • ${getString(R.string.rest)}: ${_restTimeRemaining.value}s"
        } else ""

        val exerciseName = currentExercise?.name ?: getString(R.string.workout)
        val contentTitle = "${getExerciseGroupEmoji(currentExercise?.group ?: ExerciseGroup.OTHER)} $exerciseName"
        val contentText = "${getString(R.string.time)}: $timeString • ${getString(R.string.sets)}: ${session?.setsCompleted ?: 0}$restInfo"

        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (session != null) {
                putExtra(EXTRA_EXERCISE_ID, session.exerciseId)
                putExtra(EXTRA_SESSION_ID, session.id)
            }
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)

        if (session?.status == SessionStatus.ACTIVE) {
            builder.addAction(
                0,
                getString(R.string.pause),
                buildServiceActionPendingIntent(ACTION_PAUSE_SESSION, 201)
            )
        } else if (session?.status == SessionStatus.PAUSED) {
            builder.addAction(
                0,
                getString(R.string.s_continue),
                buildServiceActionPendingIntent(ACTION_RESUME_SESSION, 202)
            )
        }

        if (session?.isResting == true && _restTimeRemaining.value > 0) {
            builder.addAction(
                0,
                getString(R.string.add_rest_time),
                buildServiceActionPendingIntent(ACTION_ADD_REST, 203)
            )
        }

        builder.addAction(
            0,
            getString(R.string.stop),
            buildServiceActionPendingIntent(ACTION_STOP_SESSION, 204)
        )

        return builder.build()
    }

    private fun updateNotification() {
        if (_currentSession.value != null) {
            notificationManager.notify(NOTIFICATION_ID, buildNotification())
        }
    }
}
