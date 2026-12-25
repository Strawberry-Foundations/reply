package org.strawberryfoundations.wear.reply.sync

import android.content.ComponentName
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.net.toUri
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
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
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.reply.sync.DataSyncSender
import org.strawberryfoundations.reply.sync.SyncMergeHelper
import org.strawberryfoundations.wear.reply.complication.ReplyComplicationService
import org.strawberryfoundations.wear.reply.tile.MainTileService
import java.io.InputStream


class SyncListenerService : WearableListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val channelCallback = object : ChannelClient.ChannelCallback() {
        override fun onChannelOpened(channel: ChannelClient.Channel) {
            super.onChannelOpened(channel)
            try {
                if (channel.path == "db-sync-channel") {
                    Wearable.getChannelClient(this@SyncListenerService).getInputStream(channel)
                        .addOnSuccessListener { inputStream: InputStream ->
                            scope.launch {
                                try {
                                    inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                                        val json = reader.readText()
                                        processJsonAndStore(json)
                                    }
                                } catch (e: Exception) {
                                    Log.e("SyncListenerService", "Failed reading channel", e)
                                }
                            }
                        }.addOnFailureListener { e: Exception ->
                            Log.e("SyncListenerService", "Failed to open channel input", e)
                        }
                }
            } catch (e: Exception) {
                Log.e("SyncListenerService", "onChannelOpened error", e)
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

    private suspend fun processJsonAndStore(json: String) {
        try {
            val result = SyncMergeHelper.applySnapshotJson(applicationContext, json)
            Log.i(
                "SyncListenerService",
                "Applied ${result.exercisesApplied} exercises, ${result.sessionsApplied} sessions, ${result.plansApplied} plans"
            )
            runCatching {
                TileService.getUpdater(applicationContext).requestUpdate(MainTileService::class.java)
            }
            runCatching {
                ComplicationDataSourceUpdateRequester.create(
                    applicationContext,
                    ComponentName(applicationContext, ReplyComplicationService::class.java)
                ).requestUpdateAll()
            }
        } catch (e: Exception) {
            Log.e("SyncListenerService", "Failed to parse/store snapshot", e)
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            if (event.type == DataEvent.TYPE_CHANGED) {
                val path = event.dataItem.uri.path
                if (path == "/db-sync") {
                    val item = DataMapItem.fromDataItem(event.dataItem)
                    val asset = item.dataMap.getAsset("dbAsset") ?: continue

                    Wearable.getDataClient(this).getFdForAsset(asset)
                        .addOnSuccessListener { result ->
                            scope.launch {
                                try {
                                    result.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                                        val json = reader.readText()
                                        processJsonAndStore(json)
                                    }
                                } catch (e: Exception) {
                                    Log.e("SyncListenerService", "Failed to apply snapshot", e)
                                }
                            }
                        }
                        .addOnFailureListener { e ->
                            Log.e("SyncListenerService", "Failed getting asset fd", e)
                        }
                }
            }
        }
    }

    override fun onMessageReceived(messageEvent: MessageEvent) {
        try {
            Log.i("SyncListenerService", "onMessageReceived: ${messageEvent.path}")
            AutoSyncManager.flushPendingSyncIfNeeded(applicationContext)

            if (messageEvent.path == "/ping") {
                Log.i("SyncListenerService", "Received ping from ${messageEvent.sourceNodeId}, sending pong...")
                Wearable.getMessageClient(this).sendMessage(messageEvent.sourceNodeId, "/pong", null)
            }

            if (messageEvent.path == "/pong") {
                Log.i("SyncListenerService", "Received pong from ${messageEvent.sourceNodeId}")
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Pong received from phone!", Toast.LENGTH_SHORT).show()
                }
            }

            if (messageEvent.path == "/request-sync") {
                Log.i("SyncListenerService", "Received sync request from phone, sending data...")
                scope.launch {
                    try {
                        val db = AppDatabase.getInstance(applicationContext)
                        val exercises = db.trainingDao().getAllIncludingDeletedOnce()
                        val sessions = db.workoutSessionDao().getAllIncludingDeletedOnce()
                        val plans = db.workoutPlanDao().getAllIncludingDeletedOnce()

                        DataSyncSender.sendDbSnapshot(
                            context = applicationContext,
                            exercises = exercises,
                            workoutSessions = sessions,
                            workoutPlans = plans,
                            isFromWearable = true
                        )
                        Log.i("SyncListenerService", "Sent ${exercises.size} exercises, ${sessions.size} sessions, ${plans.size} plans to phone")
                    } catch (e: Exception) {
                        Log.e("SyncListenerService", "Failed to send data to phone", e)
                    }
                }
            }

            if (messageEvent.path == "/sync/notify") {
                val uri = "wear://*/db-sync".toUri()
                Wearable.getDataClient(this).getDataItems(uri).addOnSuccessListener { dataItems ->
                    for (item in dataItems) {
                        val path = item.uri.path
                        if (path == "/db-sync") {
                            val dataMapItem = DataMapItem.fromDataItem(item)
                            val asset = dataMapItem.dataMap.getAsset("dbAsset") ?: continue
                            Wearable.getDataClient(this).getFdForAsset(asset)
                                .addOnSuccessListener { result ->
                                    scope.launch {
                                        result.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                                            val json = reader.readText()
                                            processJsonAndStore(json)
                                        }
                                    }
                                }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SyncListenerService", "onMessageReceived error", e)
        }
    }
}
