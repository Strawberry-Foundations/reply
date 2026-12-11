package org.strawberryfoundations.wear.reply.services

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.health.services.client.HealthServices
import androidx.health.services.client.MeasureCallback
import androidx.health.services.client.data.Availability
import androidx.health.services.client.data.DataPointContainer
import androidx.health.services.client.data.DataType
import androidx.health.services.client.data.DeltaDataType
import androidx.health.services.client.getCapabilities
import androidx.health.services.client.unregisterMeasureCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Lightweight wrapper around Wear Health Services MeasureClient for live heart-rate
 * sampling during active workouts. Gracefully degrades when permission is not granted
 * or the watch lacks a heart rate sensor.
 */
class WearHeartRateMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val measureClient = HealthServices.getClient(appContext).measureClient

    private val _currentBpm = MutableStateFlow<Int?>(null)
    val currentBpm: StateFlow<Int?> = _currentBpm.asStateFlow()

    private val samples = mutableListOf<Double>()
    private var isRegistered = false

    private val callback = object : MeasureCallback {
        override fun onAvailabilityChanged(
            dataType: DeltaDataType<*, *>,
            availability: Availability
        ) {
            // No-op: UI shows live BPM once valid readings arrive
        }

        override fun onDataReceived(data: DataPointContainer) {
            val hrPoints = data.getData(DataType.HEART_RATE_BPM)
            val latest = hrPoints.lastOrNull()?.value ?: return
            if (latest > 25.0 && latest < 240.0) {
                synchronized(samples) {
                    samples.add(latest)
                }
                _currentBpm.value = latest.roundToInt()
            }
        }
    }

    suspend fun start() {
        if (isRegistered) return
        val hasPermission = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.BODY_SENSORS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission) return

        runCatching {
            val capabilities = measureClient.getCapabilities()
            if (DataType.HEART_RATE_BPM in capabilities.supportedDataTypesMeasure) {
                measureClient.registerMeasureCallback(DataType.HEART_RATE_BPM, callback)
                isRegistered = true
            }
        }.onFailure { e ->
            Log.w("WearHeartRateMonitor", "Heart rate monitoring unavailable", e)
        }
    }

    suspend fun stop() {
        if (!isRegistered) return
        isRegistered = false
        runCatching {
            measureClient.unregisterMeasureCallback(DataType.HEART_RATE_BPM, callback)
        }
    }

    fun averageBpm(): Int? = synchronized(samples) {
        if (samples.isEmpty()) null else samples.average().roundToInt()
    }
}
