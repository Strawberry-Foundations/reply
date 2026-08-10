package org.strawberryfoundations.reply.core.wrapper

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

suspend fun SnackbarHostState.showBriefSnackbar(message: String, displayMillis: Long = 1200L) {
    coroutineScope {
        val dismissJob = launch {
            delay(displayMillis.milliseconds)
            currentSnackbarData?.dismiss()
        }
        try {
            showSnackbar(message, duration = SnackbarDuration.Indefinite)
        } finally {
            dismissJob.cancel()
        }
    }
}