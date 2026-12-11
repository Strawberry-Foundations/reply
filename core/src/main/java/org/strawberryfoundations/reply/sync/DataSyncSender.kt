package org.strawberryfoundations.reply.sync

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.core.model.DbSnapshot
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession

object DataSyncSender {
    private val senderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun sendDbSnapshotSuspend(
        context: Context,
        exercises: List<Exercise>,
        workoutSessions: List<WorkoutSession>,
        workoutPlans: List<WorkoutPlan> = emptyList(),
        isFromWearable: Boolean = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
    ): Boolean = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        try {
            val nodes = runCatching {
                Wearable.getNodeClient(appContext).connectedNodes.await()
            }.getOrDefault(emptyList())

            nodes.forEach { node ->
                runCatching {
                    Wearable.getMessageClient(appContext)
                        .sendMessage(node.id, "/sync/notify", "snapshot".toByteArray())
                        .await()
                }.onFailure { e ->
                    Log.w("DataSyncSender", "Notify failed to ${node.id}", e)
                }
            }

            val snapshot = DbSnapshot(
                exercises = exercises,
                workoutSessions = workoutSessions,
                workoutPlans = workoutPlans
            )
            val json = Json.encodeToString(DbSnapshot.serializer(), snapshot)
            val bytes = json.toByteArray(Charsets.UTF_8)
            val asset = Asset.createFromBytes(bytes)

            val path = if (isFromWearable) "/db-sync-from-wearable" else "/db-sync"
            val putDataMapReq = PutDataMapRequest.create(path).apply {
                dataMap.putLong("syncTime", System.currentTimeMillis())
                dataMap.putAsset("dbAsset", asset)
            }
            val request = putDataMapReq.asPutDataRequest().setUrgent()

            val putOk = runCatching {
                Wearable.getDataClient(appContext).putDataItem(request).await()
                true
            }.getOrElse { e ->
                Log.w("DataSyncSender", "putDataItem failed, attempting channel fallback", e)
                false
            }

            if (putOk) {
                Log.i(
                    "DataSyncSender",
                    "Sent DB snapshot: ${exercises.size} exercises, ${workoutSessions.size} sessions, ${workoutPlans.size} plans"
                )
                return@withContext true
            }

            sendViaChannelFallbackSuspend(appContext, bytes)
        } catch (e: Exception) {
            Log.e("DataSyncSender", "Failed to serialize/send snapshot", e)
            false
        }
    }

    fun sendDbSnapshot(
        context: Context,
        exercises: List<Exercise>,
        workoutSessions: List<WorkoutSession>,
        workoutPlans: List<WorkoutPlan> = emptyList(),
        isFromWearable: Boolean = false,
        onResult: (Boolean) -> Unit = {}
    ) {
        senderScope.launch {
            val ok = sendDbSnapshotSuspend(
                context = context,
                exercises = exercises,
                workoutSessions = workoutSessions,
                workoutPlans = workoutPlans,
                isFromWearable = isFromWearable
            )
            withContext(Dispatchers.Main) {
                onResult(ok)
            }
        }
    }

    fun sendPing(
        context: Context,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        senderScope.launch {
            try {
                val nodes = Wearable.getNodeClient(appContext).connectedNodes.await()
                if (nodes.isEmpty()) {
                    withContext(Dispatchers.Main) {
                        onFailure(IllegalStateException("No connected nodes"))
                    }
                    return@launch
                }
                val messageClient = Wearable.getMessageClient(appContext)
                var anySent = false
                var lastError: Exception? = null
                for (node in nodes) {
                    try {
                        messageClient.sendMessage(node.id, "/ping", "ping".toByteArray()).await()
                        anySent = true
                    } catch (e: Exception) {
                        lastError = e
                    }
                }
                withContext(Dispatchers.Main) {
                    if (anySent) onSuccess()
                    else onFailure(lastError ?: IllegalStateException("Failed to send ping"))
                }
            } catch (e: Exception) {
                Log.e("DataSyncSender", "Failed to send ping", e)
                withContext(Dispatchers.Main) { onFailure(e) }
            }
        }
    }

    private suspend fun sendViaChannelFallbackSuspend(
        context: Context,
        bytes: ByteArray
    ): Boolean {
        val nodes = runCatching {
            Wearable.getNodeClient(context).connectedNodes.await()
        }.getOrDefault(emptyList())

        if (nodes.isEmpty()) return false
        var anySuccess = false
        for (node in nodes) {
            runCatching {
                val channel = Wearable.getChannelClient(context)
                    .openChannel(node.id, "db-sync-channel")
                    .await()
                val outStream = Wearable.getChannelClient(context)
                    .getOutputStream(channel)
                    .await()
                outStream.use { stream ->
                    stream.write(bytes)
                    stream.flush()
                }
                anySuccess = true
            }.onFailure { e ->
                Log.e("DataSyncSender", "Failed channel fallback for ${node.id}", e)
            }
        }
        return anySuccess
    }
}
