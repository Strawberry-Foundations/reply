package org.strawberryfoundations.reply.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.room.entities.WorkoutSession


object SessionManager {
    private var workoutService: WorkoutService? = null
    private var isBound = false
    private var mirrorJob: Job? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _isServiceConnected = MutableStateFlow(false)
    val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

    private val _currentSession = MutableStateFlow<WorkoutSession?>(null)
    val currentSession: StateFlow<WorkoutSession?> = _currentSession.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _restTimeRemaining = MutableStateFlow(0)
    val restTimeRemaining: StateFlow<Int> = _restTimeRemaining.asStateFlow()

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as? WorkoutService.WorkoutBinder
            val boundService = binder?.getService()
            workoutService = boundService
            isBound = boundService != null
            _isServiceConnected.value = isBound

            mirrorJob?.cancel()
            if (boundService != null) {
                mirrorJob = scope.launch {
                    launch { boundService.currentSession.collect { _currentSession.value = it } }
                    launch { boundService.elapsedSeconds.collect { _elapsedSeconds.value = it } }
                    launch { boundService.restTimeRemaining.collect { _restTimeRemaining.value = it } }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            mirrorJob?.cancel()
            mirrorJob = null
            workoutService = null
            isBound = false
            _isServiceConnected.value = false
            _currentSession.value = null
            _elapsedSeconds.value = 0L
            _restTimeRemaining.value = 0
        }
    }

    fun bindService(context: Context) {
        if (!isBound) {
            val intent = Intent(context, WorkoutService::class.java)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    fun unbindService(context: Context) {
        if (isBound) {
            mirrorJob?.cancel()
            mirrorJob = null
            runCatching { context.unbindService(serviceConnection) }
            workoutService = null
            isBound = false
            _isServiceConnected.value = false
        }
    }

    fun startSession(context: Context, exerciseId: Long, weight: Double) {
        val intent = Intent(context, WorkoutService::class.java).apply {
            action = WorkoutService.ACTION_START_SESSION
            putExtra(WorkoutService.EXTRA_EXERCISE_ID, exerciseId)
            putExtra(WorkoutService.EXTRA_WEIGHT, weight)
        }
        context.startForegroundService(intent)
        bindService(context)
    }

    fun pauseSession(context: Context) {
        sendAction(context, WorkoutService.ACTION_PAUSE_SESSION)
    }

    fun resumeSession(context: Context) {
        sendAction(context, WorkoutService.ACTION_RESUME_SESSION)
    }

    fun completeSet(reps: Int) {
        workoutService?.completeSet(reps)
    }

    fun startRest(seconds: Int = 90) {
        workoutService?.startRest(seconds)
    }

    fun addRestTime(extraSeconds: Int = 15) {
        workoutService?.addRestTime(extraSeconds)
    }

    fun skipRest() {
        workoutService?.skipRest()
    }

    fun removeSet(setNumber: Int) {
        workoutService?.removeSet(setNumber)
    }

    fun updateWeight(newWeight: Double) {
        workoutService?.updateWeight(newWeight)
    }

    fun stopSession(context: Context) {
        sendAction(context, WorkoutService.ACTION_STOP_SESSION)
        unbindService(context)
    }

    private fun sendAction(context: Context, action: String) {
        val intent = Intent(context, WorkoutService::class.java).apply {
            this.action = action
        }
        context.startService(intent)
    }
}
