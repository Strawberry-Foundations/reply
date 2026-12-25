package org.strawberryfoundations.wear.reply.ui.views

import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.DevicesWearables
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.reply.sync.AutoSyncState
import org.strawberryfoundations.reply.sync.DataSyncSender
import org.strawberryfoundations.wear.reply.ui.composable.SyncConfirmDialog
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun DeviceView(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit = {},
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val deviceName = remember {
        try {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
                ?: Build.MODEL
        } catch (_: Exception) {
            Build.MODEL
        }
    }

    val exercises by viewModel.trainings.collectAsState()
    val archivedExercises by viewModel.archivedTrainings.collectAsState()
    val allSessions by sessionViewModel.allSessions.collectAsState()
    val autoSyncState by AutoSyncManager.state.collectAsState()
    val workoutCount = exercises.size
    val totalSyncExercises = exercises.size + archivedExercises.size
    val sessionCount = allSessions.size

    var showSyncConfirmDialog by remember { mutableStateOf(false) }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    if (settings.useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    }
                    showSyncConfirmDialog = true
                },
                buttonSize = EdgeButtonSize.Large,
                modifier = Modifier.scrollable(
                    state = listState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = stringResource(R.string.sync_with_smartphone),
                    )
                    Text(
                        text = stringResource(R.string.sync_button),
                        style = MaterialTheme.typography.displayMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    ) { paddingValues ->
        TransformingLazyColumn(
            state = listState,
            contentPadding = paddingValues,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Title
            item {
                ListHeader(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = MaterialSymbols.Filled.DevicesWearables,
                            contentDescription = stringResource(R.string.device),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.device),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = deviceName,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = stringResource(R.string.statistics),
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(R.string.statistics),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    DeviceStatRow(
                        label = stringResource(R.string.workouts),
                        value = workoutCount.toString()
                    )
                    DeviceStatRow(
                        label = stringResource(R.string.sessions),
                        value = sessionCount.toString()
                    )

                    val lastUpdated = settings.lastSync
                    val locale = LocalLocale.current.platformLocale
                    val lastSyncText = if (lastUpdated <= 0L) {
                        stringResource(R.string.never)
                    } else {
                        try {
                            SimpleDateFormat("dd.MM.yy HH:mm", locale)
                                .format(Date(lastUpdated))
                        } catch (_: Exception) {
                            stringResource(R.string.never)
                        }
                    }

                    DeviceStatRow(
                        label = stringResource(R.string.last_sync),
                        value = lastSyncText
                    )

                    val autoSyncLabel = when {
                        !settings.autoSyncEnabled -> "Off"
                        autoSyncState == AutoSyncState.SYNCING -> stringResource(R.string.auto_sync_status_syncing)
                        autoSyncState == AutoSyncState.PENDING || settings.hasPendingSync -> stringResource(R.string.auto_sync_status_pending)
                        autoSyncState == AutoSyncState.SYNCED -> stringResource(R.string.auto_sync_status_synced)
                        else -> "On"
                    }
                    DeviceStatRow(
                        label = stringResource(R.string.auto_sync_title),
                        value = autoSyncLabel
                    )
                }
            }
        }
    }

    if (showSyncConfirmDialog) {
        val toastTextFailed = stringResource(R.string.toast_sync_failed)
        val toastTextError = stringResource(R.string.toast_sync_error)

        SyncConfirmDialog(
            exerciseCount = totalSyncExercises,
            sessionCount = allSessions.size,
            onConfirm = {
                showSyncConfirmDialog = false
                scope.launch {
                    val db = AppDatabase.getInstance(context)
                    val allExercises = withContext(Dispatchers.IO) { db.trainingDao().getAllIncludingDeletedOnce() }
                    val allDbSessions = withContext(Dispatchers.IO) { db.workoutSessionDao().getAllIncludingDeletedOnce() }
                    val allPlans = withContext(Dispatchers.IO) { db.workoutPlanDao().getAllIncludingDeletedOnce() }
                    if (allExercises.isNotEmpty() || allDbSessions.isNotEmpty() || allPlans.isNotEmpty()) {
                        val successMsg = resources.getString(
                            R.string.toast_sync_success,
                            allExercises.count { it.deletedAt == null },
                            allDbSessions.count { it.deletedAt == null }
                        )
                        DataSyncSender.sendDbSnapshot(
                            context = context,
                            exercises = allExercises,
                            workoutSessions = allDbSessions,
                            workoutPlans = allPlans,
                            isFromWearable = true
                        ) { success ->
                            if (success) {
                                onSettingsChange { copy(lastSync = System.currentTimeMillis()) }
                                Toast.makeText(context, successMsg, Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, toastTextError, Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, toastTextFailed, Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showSyncConfirmDialog = false },
            useHapticFeedback = settings.useHapticFeedback
        )
    }
}

@Composable
private fun DeviceStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
