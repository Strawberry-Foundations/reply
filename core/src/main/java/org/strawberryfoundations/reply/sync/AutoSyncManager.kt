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
import org.strawberryfoundations.reply.room.ReplyRepository

enum class AutoSyncState {
    IDLE,
    PENDING,
    SYNCING,
    SYNCED,
    FAILED
}

/**
 * Debounced background sync trigger + offline WorkManager queue coordinator
 * for Phone <-> Wear OS.
 *
 * Persists [org.strawberryfoundations.reply.core.AppSettings.hasPendingSync] when edits
 * happen while the companion device is offline, schedules exponential-backoff retries
 * via [AutoSyncWorker], and flushes immediately on app resume or peer reconnect.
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
            val settingsStore = SettingsDataStore(appContext)
            val enabled = runCatching { settingsStore.settingsFlow.first().autoSyncEnabled }
                .getOrDefault(false)
            if (!enabled) return@launch

            runCatching {
                settingsStore.updateSettings { it.copy(hasPendingSync = true) }
            }
            if (_state.value != AutoSyncState.SYNCING) {
                _state.value = AutoSyncState.PENDING
            }

            delay(debounceMs)
            syncNow(appContext, enqueueWorkerOnFailure = true)
        }
    }

    /**
     * Checks if there are queued offline changes waiting to be synced and attempts
     * an immediate transfer. Safe to call from Activity.onResume() and WearableListenerService.
     */
    fun flushPendingSyncIfNeeded(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            val settings = runCatching {
                SettingsDataStore(appContext).settingsFlow.first()
            }.getOrNull() ?: return@launch

            if (!settings.autoSyncEnabled || !settings.hasPendingSync) return@launch

            _state.value = AutoSyncState.PENDING
            syncNow(appContext, enqueueWorkerOnFailure = true)
        }
    }

    suspend fun syncNow(
        context: Context,
        enqueueWorkerOnFailure: Boolean = true
    ): Boolean {
        val appContext = context.applicationContext
        val settingsStore = SettingsDataStore(appContext)
        val settings = runCatching {
            settingsStore.settingsFlow.first()
        }.getOrNull() ?: return false

        if (!settings.autoSyncEnabled) return false

        val nodes = runCatching {
            Wearable.getNodeClient(appContext).connectedNodes.await()
        }.getOrDefault(emptyList())

        if (nodes.isEmpty()) {
            runCatching { settingsStore.updateSettings { it.copy(hasPendingSync = true) } }
            _state.value = AutoSyncState.PENDING
            if (enqueueWorkerOnFailure) {
                AutoSyncWorker.enqueue(appContext)
            }
            return false
        }

        _state.value = AutoSyncState.SYNCING
        return try {
            val snapshot = ReplyRepository.getInstance(appContext).loadSyncSnapshotData()
            val isWatch = appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)

            val ok = DataSyncSender.sendDbSnapshotSuspend(
                context = appContext,
                exercises = snapshot.exercises,
                workoutSessions = snapshot.sessions,
                workoutPlans = snapshot.plans,
                isFromWearable = isWatch
            )
            if (ok) {
                runCatching {
                    settingsStore.updateSettings {
                        it.copy(
                            lastSync = System.currentTimeMillis(),
                            hasPendingSync = false
                        )
                    }
                }
                AutoSyncWorker.cancel(appContext)
                _state.value = AutoSyncState.SYNCED
            } else {
                runCatching { settingsStore.updateSettings { it.copy(hasPendingSync = true) } }
                _state.value = AutoSyncState.FAILED
                if (enqueueWorkerOnFailure) {
                    AutoSyncWorker.enqueue(appContext)
                }
            }
            ok
        } catch (e: Exception) {
            Log.w("AutoSyncManager", "Auto-sync failed", e)
            runCatching { settingsStore.updateSettings { it.copy(hasPendingSync = true) } }
            _state.value = AutoSyncState.FAILED
            if (enqueueWorkerOnFailure) {
                AutoSyncWorker.enqueue(appContext)
            }
            false
        }
    }
}
