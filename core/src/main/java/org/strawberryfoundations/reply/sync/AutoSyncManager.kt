package org.strawberryfoundations.reply.sync

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.room.AppDatabase

enum class AutoSyncState {
    IDLE,
    SYNCING,
    SYNCED,
    FAILED
}

/**
 * Debounced background sync trigger for Phone <-> Wear OS.
 * Automatically sends tombstones, exercises, sessions, and workout plans
 * when autoSyncEnabled is active and at least one companion node is connected.
 */
object AutoSyncManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pendingJob: Job? = null

    private val _state = MutableStateFlow(AutoSyncState.IDLE)
    val state: StateFlow<AutoSyncState> = _state.asStateFlow()

    fun scheduleSync(context: Context, debounceMs: Long = 2_500L) {
        val appContext = context.applicationContext
        pendingJob?.cancel()
        pendingJob = scope.launch {
            delay(debounceMs)
            syncNow(appContext)
        }
    }

    suspend fun syncNow(context: Context): Boolean {
        val appContext = context.applicationContext
        val settings = runCatching {
            SettingsDataStore(appContext).settingsFlow.first()
        }.getOrNull() ?: return false

        if (!settings.autoSyncEnabled) return false

        val nodes = runCatching {
            Wearable.getNodeClient(appContext).connectedNodes.await()
        }.getOrDefault(emptyList())

        if (nodes.isEmpty()) return false

        _state.value = AutoSyncState.SYNCING
        return try {
            val db = AppDatabase.getInstance(appContext)
            val exercises = db.trainingDao().getAllIncludingDeletedOnce()
            val sessions = db.workoutSessionDao().getAllIncludingDeletedOnce()
            val plans = db.workoutPlanDao().getAllIncludingDeletedOnce()
            val isWatch = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

            val ok = DataSyncSender.sendDbSnapshotSuspend(
                context = appContext,
                exercises = exercises,
                workoutSessions = sessions,
                workoutPlans = plans,
                isFromWearable = isWatch
            )
            if (ok) {
                runCatching {
                    SettingsDataStore(appContext).updateSettings {
                        it.copy(lastSync = System.currentTimeMillis())
                    }
                }
                _state.value = AutoSyncState.SYNCED
            } else {
                _state.value = AutoSyncState.FAILED
            }
            ok
        } catch (e: Exception) {
            Log.w("AutoSyncManager", "Auto-sync failed", e)
            _state.value = AutoSyncState.FAILED
            false
        }
    }
}
