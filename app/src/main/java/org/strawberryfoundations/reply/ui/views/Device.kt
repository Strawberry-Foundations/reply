package org.strawberryfoundations.reply.ui.views

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DeviceHub
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.NearMeDisabled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.wrapper.showBriefSnackbar
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.reply.sync.AutoSyncState
import org.strawberryfoundations.reply.sync.DataSyncRequestor
import org.strawberryfoundations.reply.sync.DataSyncSender
import org.strawberryfoundations.reply.sync.PingPongSnackbarEvents
import org.strawberryfoundations.reply.ui.theme.customFont
import java.text.SimpleDateFormat
import java.util.Date


@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@SuppressLint("LocalContextGetResourceValueCall", "UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun DeviceView(
    settings: AppSettings,
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale

    val workoutCount = viewModel.trainings.collectAsState().value.size
    val sessionCount = sessionViewModel.allSessions.collectAsState().value.size
    val autoSyncState = AutoSyncManager.state.collectAsState().value

    val scope = rememberCoroutineScope()
    val isSending = remember { mutableStateOf(false) }
    val isRequesting = remember { mutableStateOf(false) }
    val isLoadingNodes = remember { mutableStateOf(false) }
    val nodesState = remember { mutableStateOf<List<Node>>(emptyList()) }
    val snackbarHostState = remember { SnackbarHostState() }

    val lastUpdated = settings.lastSync
    val lastSyncText = if (lastUpdated <= 0L) {
        stringResource(R.string.never)
    } else {
        try {
            SimpleDateFormat("d. MMM yy, HH:mm", locale)
                .format(Date(lastUpdated))
        } catch (_: Exception) {
            stringResource(R.string.never)
        }
    }

    val pullState = rememberPullToRefreshState()

    fun refreshNodes(showResultSnackbar: Boolean) {
        isLoadingNodes.value = true
        try {
            val nodeClient = Wearable.getNodeClient(context)
            nodeClient.connectedNodes
                .addOnSuccessListener { nodes ->
                    nodesState.value = nodes
                    isLoadingNodes.value = false
                    if (showResultSnackbar) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.found_nodes, nodes.size)
                            )
                        }
                    }
                }
                .addOnFailureListener { e ->
                    isLoadingNodes.value = false
                    Log.w("DeviceView", "Failed listing nodes", e)
                    if (showResultSnackbar) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.failed_listing_nodes, e.message ?: "")
                            )
                        }
                    }
                }
        } catch (e: Exception) {
            isLoadingNodes.value = false
            Log.w("DeviceView", "Error while checking nodes", e)
            if (showResultSnackbar) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.error_colon, e.message ?: "")
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshNodes(showResultSnackbar = false)
    }

    LaunchedEffect(Unit) {
        PingPongSnackbarEvents.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val isSyncBusy = isSending.value || isRequesting.value
    val hasConnectedNodes = nodesState.value.isNotEmpty()

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        PullToRefreshBox(
            modifier = Modifier.fillMaxSize(),
            isRefreshing = isLoadingNodes.value,
            onRefresh = { refreshNodes(showResultSnackbar = true) },
            state = pullState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullState,
                    isRefreshing = isLoadingNodes.value,
                    modifier = Modifier.align(Alignment.TopCenter),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    containerColor = MaterialTheme.colorScheme.primary
                )
            },
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Statistics
                item {
                    DeviceSectionHeader(
                        icon = Icons.Rounded.BarChart,
                        title = stringResource(id = R.string.statistics)
                    )
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.workouts),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = workoutCount.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.sessions),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = sessionCount.toString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Device & Sync
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    DeviceSectionHeader(
                        icon = Icons.Rounded.Sync,
                        title = stringResource(id = R.string.device_sync_title)
                    )
                }

                item {
                    Text(
                        text = stringResource(id = R.string.device_sync_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 20.sp,
                    )
                }

                // Device & Sync statistics
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = stringResource(id = R.string.info),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = stringResource(id = R.string.device_status),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(id = R.string.last_db_sync),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = lastSyncText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(id = R.string.nodes_discovered),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${nodesState.value.size}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = stringResource(id = R.string.auto_sync_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val statusLabel = when {
                                    !settings.autoSyncEnabled -> "Off"
                                    autoSyncState == AutoSyncState.SYNCING -> stringResource(R.string.syncing)
                                    autoSyncState == AutoSyncState.PENDING || settings.hasPendingSync -> stringResource(R.string.auto_sync_status_pending)
                                    autoSyncState == AutoSyncState.SYNCED -> "OK"
                                    autoSyncState == AutoSyncState.FAILED -> "Retry"
                                    else -> "On"
                                }
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when {
                                        !settings.autoSyncEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
                                        autoSyncState == AutoSyncState.FAILED -> MaterialTheme.colorScheme.error
                                        autoSyncState == AutoSyncState.PENDING || settings.hasPendingSync -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                        }
                    }
                }

                // Actions
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = { refreshNodes(showResultSnackbar = true) },
                            enabled = !isLoadingNodes.value && !isSyncBusy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.refresh_devices),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    scope.launch {
                                        isSending.value = true
                                        try {
                                            val db = AppDatabase.getInstance(context)
                                            val trainings = withContext(Dispatchers.IO) { db.trainingDao().getAllIncludingDeletedOnce() }
                                            val sessions = withContext(Dispatchers.IO) { db.workoutSessionDao().getAllIncludingDeletedOnce() }
                                            val plans = withContext(Dispatchers.IO) { db.workoutPlanDao().getAllIncludingDeletedOnce() }

                                            if (trainings.isNotEmpty() || sessions.isNotEmpty() || plans.isNotEmpty()) {
                                                val isWatch = context.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH)
                                                DataSyncSender.sendDbSnapshot(
                                                    context = context,
                                                    exercises = trainings,
                                                    workoutSessions = sessions,
                                                    workoutPlans = plans,
                                                    isFromWearable = isWatch
                                                )
                                                snackbarHostState.showSnackbar(context.getString(R.string.db_snapshot_queued))
                                            } else {
                                                snackbarHostState.showSnackbar(context.getString(R.string.no_trainings_to_send))
                                            }
                                        } catch (e: Exception) {
                                            snackbarHostState.showSnackbar(context.getString(R.string.send_failed, e.message ?: ""))
                                        } finally {
                                            isSending.value = false
                                        }
                                    }
                                },
                                enabled = !isSyncBusy && hasConnectedNodes,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(vertical = 16.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (isSending.value) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Upload, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isSending.value) {
                                            stringResource(R.string.syncing)
                                        } else {
                                            stringResource(R.string.to_watch)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FilledTonalButton(
                                onClick = {
                                    isRequesting.value = true
                                    try {
                                        DataSyncRequestor.requestSyncFromWearable(
                                            context = context,
                                            onSuccess = {
                                                isRequesting.value = false
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(context.getString(R.string.sync_request_sent))
                                                }
                                            },
                                            onFailure = { e ->
                                                isRequesting.value = false
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        context.getString(R.string.sync_request_failed, e.message ?: "")
                                                    )
                                                }
                                            }
                                        )
                                    } catch (e: Exception) {
                                        isRequesting.value = false
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                context.getString(R.string.error_colon, e.message ?: "")
                                            )
                                        }
                                    }
                                },
                                enabled = !isSyncBusy && hasConnectedNodes,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(20.dp),
                                contentPadding = PaddingValues(vertical = 16.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    if (isRequesting.value) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(24.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Download, contentDescription = null)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = if (isRequesting.value) {
                                            stringResource(R.string.syncing)
                                        } else {
                                            stringResource(R.string.from_watch)
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Connected nodes
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    DeviceSectionHeader(
                        icon = Icons.Rounded.DeviceHub,
                        title = stringResource(id = R.string.connected_nodes)
                    )
                }

                if (nodesState.value.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = stringResource(id = R.string.no_connected_nodes_found),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = stringResource(id = R.string.no_device_connected_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(nodesState.value, key = { it.id }) { node ->
                        val shape = RoundedCornerShape(24.dp)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(shape)
                                .clickable {
                                    scope.launch {
                                        snackbarHostState.showBriefSnackbar(
                                            message = context.getString(R.string.sending_ping_to, node.displayName)
                                        )
                                        DataSyncRequestor.sendPing(
                                            context = context,
                                            nodeId = node.id,
                                            onFailure = { e ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Ping failed: ${e.message}")
                                                }
                                            }
                                        )
                                    }
                                },
                            shape = shape,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Watch,
                                    contentDescription = stringResource(id = R.string.info),
                                    modifier = Modifier.padding(end = 12.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = node.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = node.id,
                                        style = customFont.numeralMedium,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                val badgeContainer = if (node.isNearby) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                                val badgeContent = if (node.isNearby) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }

                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = badgeContainer,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (node.isNearby) Icons.Rounded.NearMe else Icons.Rounded.NearMeDisabled,
                                            contentDescription = null,
                                            tint = badgeContent,
                                            modifier = Modifier.size(16.dp)
                                        )

                                        Text(
                                            text = if (node.isNearby) stringResource(R.string.connected) else stringResource(R.string.not_connected),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = badgeContent,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1
        )
    }
}
