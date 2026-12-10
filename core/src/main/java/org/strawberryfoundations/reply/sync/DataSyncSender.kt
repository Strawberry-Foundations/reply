package org.strawberryfoundations.reply.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.core.model.DbSnapshot
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.io.OutputStream
import java.util.concurrent.atomic.AtomicInteger

object DataSyncSender {
    fun sendDbSnapshot(
        context: Context,
        exercises: List<Exercise>,
        workoutSessions: List<WorkoutSession>,
        isFromWearable: Boolean = false,
        onResult: (Boolean) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Wearable.getNodeClient(appContext).connectedNodes
                    .addOnSuccessListener { nodes ->
                        Log.i("DataSyncSender", "Connected nodes before send: ${nodes.map { it.id + ':' + it.displayName }}")
                        nodes.forEach { node ->
                            Wearable.getMessageClient(appContext).sendMessage(
                                node.id,
                                "/sync/notify",
                                "snapshot".toByteArray()
                            ).addOnSuccessListener {
                                Log.i("DataSyncSender", "Notify sent to ${node.id}")
                            }.addOnFailureListener { e ->
                                Log.w("DataSyncSender", "Notify failed to ${node.id}", e)
                            }
                        }
                    }

                val snapshot = DbSnapshot(exercises = exercises, workoutSessions = workoutSessions)
                val json = Json.encodeToString(DbSnapshot.serializer(), snapshot)
                val bytes = json.toByteArray(Charsets.UTF_8)
                val asset = Asset.createFromBytes(bytes)

                val path = if (isFromWearable) "/db-sync-from-wearable" else "/db-sync"
                val putDataMapReq = PutDataMapRequest.create(path)
                putDataMapReq.dataMap.putLong("syncTime", System.currentTimeMillis())
                putDataMapReq.dataMap.putAsset("dbAsset", asset)
                val request = putDataMapReq.asPutDataRequest().setUrgent()

                Wearable.getDataClient(appContext).putDataItem(request)
                    .addOnSuccessListener { _ ->
                        Log.i("DataSyncSender", "Successfully sent DB snapshot: ${exercises.size} exercises, ${workoutSessions.size} sessions")
                        CoroutineScope(Dispatchers.Main).launch { onResult(true) }
                    }
                    .addOnFailureListener { e ->
                        Log.w("DataSyncSender", "putDataItem failed, attempting channel fallback", e)
                        sendViaChannelFallback(appContext, bytes, onResult)
                    }
            } catch (e: Exception) {
                Log.e("DataSyncSender", "Failed to serialize/send snapshot", e)
                withContext(Dispatchers.Main) { onResult(false) }
            }
        }
    }

    @Deprecated("Use sendDbSnapshot with workoutSessions parameter")
    fun sendDbSnapshot(context: Context, trainings: List<Exercise>) {
        sendDbSnapshot(context, trainings, emptyList())
    }

    fun sendPing(
        context: Context,
        onSuccess: () -> Unit = {},
        onFailure: (Exception) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                Wearable.getNodeClient(appContext).connectedNodes
                    .addOnSuccessListener { nodes ->
                        if (nodes.isEmpty()) {
                            onFailure(IllegalStateException("No connected nodes"))
                            return@addOnSuccessListener
                        }
                        val messageClient = Wearable.getMessageClient(appContext)
                        nodes.forEach { node ->
                            messageClient.sendMessage(node.id, "/ping", "ping".toByteArray())
                                .addOnSuccessListener {
                                    Log.i("DataSyncSender", "Ping sent to ${node.displayName}")
                                    onSuccess()
                                }
                                .addOnFailureListener { e ->
                                    Log.e("DataSyncSender", "Failed to send ping to ${node.displayName}", e)
                                    onFailure(e)
                                }
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("DataSyncSender", "Failed to list nodes for ping", e)
                        onFailure(e)
                    }
            } catch (e: Exception) {
                Log.e("DataSyncSender", "Failed to send ping", e)
                onFailure(e)
            }
        }
    }

    private fun sendViaChannelFallback(
        context: Context,
        bytes: ByteArray,
        onResult: (Boolean) -> Unit
    ) {
        Wearable.getNodeClient(context).connectedNodes
            .addOnSuccessListener { nodes ->
                if (nodes.isEmpty()) {
                    CoroutineScope(Dispatchers.Main).launch { onResult(false) }
                    return@addOnSuccessListener
                }
                val remaining = AtomicInteger(nodes.size)
                var anySuccess = false

                fun finishOne(success: Boolean) {
                    if (success) anySuccess = true
                    if (remaining.decrementAndGet() == 0) {
                        CoroutineScope(Dispatchers.Main).launch { onResult(anySuccess) }
                    }
                }

                nodes.forEach { node ->
                    Wearable.getChannelClient(context).openChannel(node.id, "db-sync-channel")
                        .addOnSuccessListener { channel ->
                            Wearable.getChannelClient(context).getOutputStream(channel)
                                .addOnSuccessListener { outStream: OutputStream ->
                                    try {
                                        outStream.write(bytes)
                                        outStream.flush()
                                        outStream.close()
                                        Log.i("DataSyncSender", "Sent snapshot via channel to ${node.id}")
                                        finishOne(true)
                                    } catch (e: Exception) {
                                        Log.e("DataSyncSender", "Failed writing to channel for ${node.id}", e)
                                        finishOne(false)
                                    }
                                }
                                .addOnFailureListener { e: Exception ->
                                    Log.e("DataSyncSender", "Failed getting channel output for ${node.id}", e)
                                    finishOne(false)
                                }
                        }
                        .addOnFailureListener { e: Exception ->
                            Log.e("DataSyncSender", "Failed to open channel for ${node.id}", e)
                            finishOne(false)
                        }
                }
            }
            .addOnFailureListener { e ->
                Log.e("DataSyncSender", "Failed to list nodes for channel fallback", e)
                CoroutineScope(Dispatchers.Main).launch { onResult(false) }
            }
    }
}
