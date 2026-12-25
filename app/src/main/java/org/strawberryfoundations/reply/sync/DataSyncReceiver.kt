package org.strawberryfoundations.reply.sync

import android.content.pm.PackageManager
import android.util.Log
import com.google.android.gms.wearable.ChannelClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.room.AppDatabase
import java.io.InputStream


class DataSyncReceiver : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val channelCallback = object : ChannelClient.ChannelCallback() {
        override fun onChannelOpened(channel: ChannelClient.Channel) {
            super.onChannelOpened(channel)
            if (channel.path == "db-sync-channel") {
                Wearable.getChannelClient(this@DataSyncReceiver).getInputStream(channel)
                    .addOnSuccessListener { inputStream: InputStream ->
                        scope.launch {
                            try {
                                inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                                    val json = reader.readText()
                                    val applied = SyncMergeHelper.applySnapshotJson(applicationContext, json)
                                    Log.i(
                                        "DataSyncReceiver",
                                        "Applied ${applied.exercisesApplied} exercises and ${applied.sessionsApplied} sessions via channel"
                                    )
                                }
                            } catch (e: Exception) {
                                Log.e("DataSyncReceiver", "Failed reading sync channel", e)
                            }
                        }
                    }
                    .addOnFailureListener { e ->
                        Log.e("DataSyncReceiver", "Failed opening sync channel stream", e)
                    }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        Wearable.getChannelClient(this).registerChannelCallback(channelCallback)
    }

    override fun onDestroy() {
        Wearable.getChannelClient(this).unregisterChannelCallback(channelCallback)
        scope.cancel()
        super.onDestroy()
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        Log.i("DataSyncReceiver", "onMessageReceived: ${messageEvent.path}")
        AutoSyncManager.flushPendingSyncIfNeeded(applicationContext)
        when (messageEvent.path) {
            "/request-sync" -> {
                Log.i("DataSyncReceiver", "Received sync request from ${messageEvent.sourceNodeId}, sending data...")
                scope.launch {
                    try {
                        val db = AppDatabase.getInstance(applicationContext)
                        val trainings = db.trainingDao().getAllIncludingDeletedOnce()
                        val sessions = db.workoutSessionDao().getAllIncludingDeletedOnce()
                        val plans = db.workoutPlanDao().getAllIncludingDeletedOnce()

                        val isWatch = packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
                        DataSyncSender.sendDbSnapshot(
                            context = applicationContext,
                            exercises = trainings,
                            workoutSessions = sessions,
                            workoutPlans = plans,
                            isFromWearable = isWatch
                        )
                    } catch (e: Exception) {
                        Log.e("DataSyncReceiver", "Failed to send data in response to request", e)
                    }
                }
            }
            "/ping" -> {
                Log.i("DataSyncReceiver", "Received Ping from ${messageEvent.sourceNodeId}, sending Pong...")
                Wearable.getMessageClient(this)
                    .sendMessage(messageEvent.sourceNodeId, "/pong", "pong".toByteArray())
            }
            "/pong" -> {
                Log.i("DataSyncReceiver", "Received Pong from ${messageEvent.sourceNodeId}")
                PingPongSnackbarEvents.emit("\uD83C\uDFD3 " + applicationContext.getString(R.string.pong_received))
            }
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        Log.i("DataSyncReceiver", "onDataChanged called with ${dataEvents.count} events")
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                val path = event.dataItem.uri.path
                Log.i("DataSyncReceiver", "Data changed event for path: $path")

                if (path == "/db-sync" || path == "/db-sync-from-wearable") {
                    Log.i("DataSyncReceiver", "Processing sync data from path: $path")
                    val item = DataMapItem.fromDataItem(event.dataItem)
                    val asset = item.dataMap.getAsset("dbAsset")
                    if (asset == null) {
                        Log.w("DataSyncReceiver", "No asset found in data item")
                        continue
                    }

                    Wearable.getDataClient(this).getFdForAsset(asset)
                        .addOnSuccessListener { result ->
                            Log.i("DataSyncReceiver", "Got asset file descriptor, reading data...")
                            scope.launch {
                                try {
                                    result.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                                        val json = reader.readText()
                                        Log.i("DataSyncReceiver", "Read JSON data: ${json.length} bytes")
                                        val applied = SyncMergeHelper.applySnapshotJson(applicationContext, json)
                                        val source = if (path == "/db-sync-from-wearable") "Wearable" else "Phone/Other"
                                        Log.i(
                                            "DataSyncReceiver",
                                            "Successfully applied ${applied.exercisesApplied} exercises and ${applied.sessionsApplied} sessions from $source"
                                        )
                                    }
                                } catch (e: Exception) {
                                    Log.e("DataSyncReceiver", "Failed to apply snapshot", e)
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e("DataSyncReceiver", "Failed getting asset fd", e)
                        }
                } else {
                    Log.d("DataSyncReceiver", "Ignoring path: $path")
                }
            }
        }
    }
}
