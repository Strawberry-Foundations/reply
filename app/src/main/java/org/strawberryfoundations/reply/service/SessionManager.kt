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
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession

data class ActiveRoutineState(
    val plan: WorkoutPlan,
    val exercises: List<Exercise>,
    val currentIndex: Int = 0
) {
    val currentExercise: Exercise? get() = exercises.getOrNull(currentIndex)
    val nextExercise: Exercise? get() = exercises.getOrNull(currentIndex + 1)
    val hasNext: Boolean get() = currentIndex + 1 < exercises.size
}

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

    private val _activeRoutine = MutableStateFlow<ActiveRoutineState?>(null)
    val activeRoutine: StateFlow<ActiveRoutineState?> = _activeRoutine.asStateFlow()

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

    fun startSession(
        context: Context,
        exerciseId: Long,
        weight: Double,
        planId: Long? = null,
        totalSets: Int? = null
    ) {
        val intent = Intent(context, WorkoutService::class.java).apply {
            action = WorkoutService.ACTION_START_SESSION
            putExtra(WorkoutService.EXTRA_EXERCISE_ID, exerciseId)
            putExtra(WorkoutService.EXTRA_WEIGHT, weight)
            if (planId != null) putExtra(WorkoutService.EXTRA_PLAN_ID, planId)
            if (totalSets != null) putExtra(WorkoutService.EXTRA_TOTAL_SETS, totalSets)
        }
        context.startForegroundService(intent)
        bindService(context)
    }

    fun startRoutine(
        context: Context,
        plan: WorkoutPlan,
        resolvedExercises: List<Exercise>
    ): Exercise? {
        if (resolvedExercises.isEmpty()) return null
        val first = resolvedExercises.first()
        val firstItem = plan.decodedItems().firstOrNull()
        _activeRoutine.value = ActiveRoutineState(
            plan = plan,
            exercises = resolvedExercises,
            currentIndex = 0
        )
        startSession(
            context = context,
            exerciseId = first.id,
            weight = first.weight ?: 0.0,
            planId = plan.id,
            totalSets = firstItem?.targetSets
        )
        return first
    }

    fun advanceRoutine(context: Context): Exercise? {
        val routine = _activeRoutine.value ?: return null
        val nextIndex = routine.currentIndex + 1
        val nextExercise = routine.exercises.getOrNull(nextIndex)
        if (nextExercise == null) {
            _activeRoutine.value = null
            stopSession(context)
            return null
        }
        val planItems = routine.plan.decodedItems()
        val nextTargetSets = planItems.getOrNull(nextIndex)?.targetSets
        _activeRoutine.value = routine.copy(currentIndex = nextIndex)

        // WorkoutService.startNewSession gracefully completes the previous session before starting the next
        startSession(
            context = context,
            exerciseId = nextExercise.id,
            weight = nextExercise.weight ?: 0.0,
            planId = routine.plan.id,
            totalSets = nextTargetSets
        )
        return nextExercise
    }

    fun clearRoutine() {
        _activeRoutine.value = null
    }

    fun pauseSession(context: Context) {
        sendAction(context, WorkoutService.ACTION_PAUSE_SESSION)
    }

    fun resumeSession(context: Context) {
        sendAction(context, WorkoutService.ACTION_RESUME_SESSION)
    }

    fun completeSet(
        reps: Int,
        setType: SetType = SetType.WORKING,
        rpe: Int? = null,
        durationSeconds: Int? = null,
        distanceMeters: Double? = null
    ) {
        workoutService?.completeSet(
            reps = reps,
            setType = setType,
            rpe = rpe,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters
        )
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
        workoutService?.editSet(
            setNumber = setNumber,
            weight = weight,
            reps = reps,
            setType = setType,
            rpe = rpe,
            durationSeconds = durationSeconds,
            distanceMeters = distanceMeters
        )
    }

    fun updateNotes(notes: String) {
        workoutService?.updateNotes(notes)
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
        _activeRoutine.value = null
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
