package org.strawberryfoundations.reply.ui.views

import android.annotation.SuppressLint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.Weight
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.BackupManager
import org.strawberryfoundations.reply.core.getAppVersion
import org.strawberryfoundations.reply.health.HealthConnectManager
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.ui.composable.WeightStepsDialog
import org.strawberryfoundations.reply.widget.ReplyGlanceWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale


@SuppressLint("LocalContextGetResourceValueCall")
@Composable
fun BackupSettingsSection(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    snackbarHostState: SnackbarHostState? = null
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val backupManager = remember { BackupManager(context) }

    var isExporting by remember { mutableStateOf(false) }
    var isExportingCsv by remember { mutableStateOf(false) }
    var isExportingHealthConnect by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var isMerging by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pendingImportUri by remember { mutableStateOf<android.net.Uri?>(null) }

    fun notifyUser(message: String) {
        snackbarHostState?.let { host ->
            coroutineScope.launch { host.showSnackbar(message) }
        }
    }

    fun runHealthConnectExport() {
        coroutineScope.launch {
            isExportingHealthConnect = true
            val message = try {
                val count = HealthConnectManager.exportCompletedSessions(context)
                context.getString(R.string.health_connect_exported, count)
            } catch (e: Exception) {
                context.getString(R.string.backup_error, e.message ?: "")
            }
            isExportingHealthConnect = false
            notifyUser(message)
        }
    }

    val healthConnectPermissionLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectManager.createPermissionRequestContract()
    ) { granted ->
        if (granted.containsAll(HealthConnectManager.PERMISSIONS)) {
            runHealthConnectExport()
        } else {
            notifyUser(context.getString(R.string.health_connect_permission_denied))
        }
    }

    // CSV Export Launcher
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                isExportingCsv = true
                val message = try {
                    val outputStream = context.contentResolver.openOutputStream(it)
                    if (outputStream != null && backupManager.exportSessionsCsv(outputStream)) {
                        context.getString(R.string.csv_export_success)
                    } else {
                        context.getString(R.string.csv_export_failed)
                    }
                } catch (e: Exception) {
                    context.getString(R.string.backup_error, e.message ?: "")
                }
                isExportingCsv = false
                notifyUser(message)
            }
        }
    }

    // Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        uri?.let {
            coroutineScope.launch {
                isExporting = true
                val message = try {
                    val outputStream = context.contentResolver.openOutputStream(it)
                    if (outputStream != null && backupManager.exportBackup(outputStream)) {
                        context.getString(R.string.backup_export_success)
                    } else {
                        context.getString(R.string.backup_export_failed)
                    }
                } catch (e: Exception) {
                    context.getString(R.string.backup_error, e.message ?: "")
                }
                isExporting = false
                notifyUser(message)
            }
        }
    }

    // Import Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            pendingImportUri = it
            showImportDialog = true
        }
    }

    if (showImportDialog && pendingImportUri != null) {
        AlertDialog(
            onDismissRequest = {
                showImportDialog = false
                pendingImportUri = null
            },
            title = { Text(stringResource(R.string.backup_import_options)) },
            text = {
                Column {
                    Text(stringResource(R.string.backup_import_options_desc))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.backup_import_replace_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isMerging = true
                                val message = try {
                                    val inputStream = context.contentResolver.openInputStream(pendingImportUri!!)
                                    if (inputStream != null && backupManager.importBackupMerge(inputStream)) {
                                        context.getString(R.string.backup_merge_success)
                                    } else {
                                        context.getString(R.string.backup_import_failed)
                                    }
                                } catch (e: Exception) {
                                    context.getString(R.string.backup_error, e.message ?: "")
                                }
                                isMerging = false
                                showImportDialog = false
                                pendingImportUri = null
                                notifyUser(message)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(stringResource(R.string.backup_merge))
                    }

                    Button(
                        onClick = {
                            coroutineScope.launch {
                                isImporting = true
                                val message = try {
                                    val inputStream = context.contentResolver.openInputStream(pendingImportUri!!)
                                    if (inputStream != null && backupManager.importBackup(inputStream)) {
                                        context.getString(R.string.backup_import_success)
                                    } else {
                                        context.getString(R.string.backup_import_failed)
                                    }
                                } catch (e: Exception) {
                                    context.getString(R.string.backup_error, e.message ?: "")
                                }
                                isImporting = false
                                showImportDialog = false
                                pendingImportUri = null
                                notifyUser(message)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.backup_replace))
                    }

                    OutlinedButton(
                        onClick = {
                            showImportDialog = false
                            pendingImportUri = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        )
    }

    val isBusy = isExporting || isExportingCsv || isExportingHealthConnect || isImporting || isMerging

    SettingsItem(
        icon = Icons.Rounded.AutoAwesome,
        title = stringResource(R.string.auto_sync_title),
        subtitle = stringResource(R.string.auto_sync_description),
        onClick = {
            val newValue = !settings.autoSyncEnabled
            if (settings.useHapticFeedback && newValue) {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
            }
            onSettingsChange { copy(autoSyncEnabled = newValue) }
        },
        trailingContent = {
            Switch(
                checked = settings.autoSyncEnabled,
                onCheckedChange = { checked ->
                    if (settings.useHapticFeedback && checked) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    }
                    onSettingsChange { copy(autoSyncEnabled = checked) }
                }
            )
        }
    )

    SettingsSectionDivider()

    SettingsItem(
        icon = Icons.Rounded.Upload,
        title = stringResource(R.string.backup_export),
        subtitle = stringResource(R.string.backup_export_desc_with_trainings),
        onClick = if (!isBusy) {
            {
                val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())
                exportLauncher.launch("reply_backup_$timestamp.json")
            }
        } else null,
        trailingContent = if (isExporting) {
            {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
        } else null
    )

    SettingsSectionDivider()

    SettingsItem(
        icon = Icons.Rounded.TableChart,
        title = stringResource(R.string.export_csv),
        subtitle = stringResource(R.string.backup_export_desc_with_trainings),
        onClick = if (!isBusy) {
            {
                val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.getDefault()).format(Date())
                csvExportLauncher.launch("reply_sessions_$timestamp.csv")
            }
        } else null,
        trailingContent = if (isExportingCsv) {
            {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
        } else null
    )

    SettingsSectionDivider()

    SettingsItem(
        icon = Icons.Rounded.HealthAndSafety,
        title = stringResource(R.string.health_connect_title),
        subtitle = stringResource(R.string.health_connect_sync),
        onClick = if (!isBusy) {
            {
                if (!HealthConnectManager.isAvailable(context)) {
                    notifyUser(context.getString(R.string.health_connect_unavailable))
                } else {
                    coroutineScope.launch {
                        if (HealthConnectManager.hasAllPermissions(context)) {
                            runHealthConnectExport()
                        } else {
                            healthConnectPermissionLauncher.launch(HealthConnectManager.PERMISSIONS)
                        }
                    }
                }
            }
        } else null,
        trailingContent = if (isExportingHealthConnect) {
            {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
        } else null
    )

    SettingsSectionDivider()

    SettingsItem(
        icon = Icons.Rounded.Download,
        title = stringResource(R.string.backup_import),
        subtitle = stringResource(R.string.backup_import_desc_with_trainings),
        onClick = if (!isBusy) {
            { importLauncher.launch(arrayOf("application/json")) }
        } else null,
        trailingContent = if (isImporting || isMerging) {
            {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            }
        } else null
    )
}


@Composable
fun SettingsSectionTitle(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SettingsGroupCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        content = { Column(content = content) }
    )
}

@Composable
private fun SettingsSectionDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    )
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val itemModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Row(
        modifier = itemModifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.width(16.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailingContent != null) {
            Spacer(Modifier.width(12.dp))
            trailingContent()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("DefaultLocale", "UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun SettingsView(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    onDebugClick: () -> Unit,
    onChangelogClick: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }

    val appVersion = remember { getAppVersion(context) }
    val githubUrl = "https://github.com/Strawberry-Foundations/reply"

    var showDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { _ ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Appearance Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_appearance),
                    icon = Icons.Rounded.ColorLens
                )
            }
            item {
                SettingsGroupCard {
                    SettingsItem(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.dynamic_colors),
                        subtitle = stringResource(R.string.dynamic_colors_description),
                        onClick = {
                            onSettingsChange { copy(useDynamicColors = !settings.useDynamicColors) }
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.useDynamicColors,
                                onCheckedChange = { checked ->
                                    onSettingsChange { copy(useDynamicColors = checked) }
                                }
                            )
                        }
                    )
                }
            }

            // Interaction Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_interaction),
                    icon = Icons.Rounded.TouchApp,
                )
            }

            item {
                SettingsGroupCard {
                    SettingsItem(
                        icon = Icons.Rounded.Vibration,
                        title = stringResource(R.string.haptic_feedback_title),
                        subtitle = stringResource(R.string.haptic_feedback_description),
                        onClick = {
                            val newValue = !settings.useHapticFeedback
                            if (newValue) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onSettingsChange { copy(useHapticFeedback = newValue) }
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.useHapticFeedback,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    onSettingsChange { copy(useHapticFeedback = checked) }
                                }
                            )
                        }
                    )
                }
            }

            // Workout Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_workout),
                    icon = Icons.Rounded.FitnessCenter
                )
            }

            item {
                val restDurations = remember { listOf(45, 60, 90, 120, 180) }
                val weeklyGoals = remember { listOf(2, 3, 4, 5, 6, 7) }
                val settingsScope = rememberCoroutineScope()
                SettingsGroupCard {
                    SettingsItem(
                        icon = Icons.Rounded.Timer,
                        title = stringResource(R.string.auto_rest_timer_title),
                        subtitle = stringResource(R.string.auto_rest_timer_description),
                        onClick = {
                            val newValue = !settings.autoStartRestTimer
                            if (settings.useHapticFeedback && newValue) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onSettingsChange { copy(autoStartRestTimer = newValue) }
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.autoStartRestTimer,
                                onCheckedChange = { checked ->
                                    if (settings.useHapticFeedback && checked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    onSettingsChange { copy(autoStartRestTimer = checked) }
                                }
                            )
                        }
                    )

                    SettingsSectionDivider()

                    SettingsItem(
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        title = stringResource(R.string.auto_update_weight_title),
                        subtitle = stringResource(R.string.auto_update_weight_description),
                        onClick = {
                            val newValue = !settings.autoUpdateExerciseWeight
                            if (settings.useHapticFeedback && newValue) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onSettingsChange { copy(autoUpdateExerciseWeight = newValue) }
                        },
                        trailingContent = {
                            Switch(
                                checked = settings.autoUpdateExerciseWeight,
                                onCheckedChange = { checked ->
                                    if (settings.useHapticFeedback && checked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    onSettingsChange { copy(autoUpdateExerciseWeight = checked) }
                                }
                            )
                        }
                    )

                    SettingsSectionDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.rest_duration_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            restDurations.forEach { seconds ->
                                val selected = settings.defaultRestSeconds == seconds
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                        onSettingsChange { copy(defaultRestSeconds = seconds) }
                                    },
                                    label = {
                                        Text(
                                            text = "${seconds}s",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                )
                            }
                        }
                    }

                    SettingsSectionDivider()

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.weekly_goal),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weeklyGoals.forEach { goal ->
                                val selected = settings.weeklyGoalSessions == goal
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                        onSettingsChange { copy(weeklyGoalSessions = goal) }
                                        settingsScope.launch {
                                            runCatching { ReplyGlanceWidget.refresh(context) }
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = "$goal / wk",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Weight Steps Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.weight_steps_section),
                    icon = MaterialSymbols.Filled.Weight
                )
            }

            item {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { showDialog = true },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.edit),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            VerticalDivider(
                                modifier = Modifier
                                    .height(28.dp)
                                    .padding(horizontal = 10.dp),
                                thickness = 1.dp
                            )
                            settings.weightSteps.sorted().forEach { step ->
                                AssistChip(
                                    onClick = { showDialog = true },
                                    label = {
                                        Text(
                                            text = "${formatWeightValue(step, locale)} kg",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    },
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }

                        Text(
                            text = stringResource(R.string.tap_to_edit_steps),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }
            }

            // Backup & Sync Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.backup_sync_section),
                    icon = Icons.Rounded.Sync
                )
            }
            item {
                SettingsGroupCard {
                    BackupSettingsSection(
                        settings = settings,
                        onSettingsChange = onSettingsChange,
                        snackbarHostState = snackbarHostState
                    )
                }
            }

            // About Section
            item {
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_about),
                    icon = Icons.Rounded.Info
                )
            }

            item {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var clickCount by remember { mutableIntStateOf(0) }
                        var lastClickTime by remember { mutableLongStateOf(0L) }

                        Image(
                            painter = painterResource(R.drawable.splash),
                            contentDescription = null,
                            modifier = Modifier
                                .size(56.dp)
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() }
                                ) {
                                    val currentTime = System.currentTimeMillis()
                                    if (currentTime - lastClickTime < 500) {
                                        clickCount++
                                    } else {
                                        clickCount = 1
                                    }
                                    lastClickTime = currentTime

                                    if (clickCount >= 5) {
                                        clickCount = 0
                                        onDebugClick()
                                    }
                                },
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displayLarge,
                            fontSize = 28.sp,
                            lineHeight = 28.sp,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.app_motto),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.about_version, appVersion),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.about_copyright),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.about_all_rights_reserved),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.stbfnds),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(28.dp)
                                    .padding(end = 6.dp)
                            )
                            Text(
                                text = "#stbfnds",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                        Text(
                            text = "Progress is the answer.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    SettingsSectionDivider()

                    SettingsItem(
                        icon = Icons.Rounded.Newspaper,
                        title = stringResource(R.string.whats_new),
                        onClick = onChangelogClick
                    )

                    SettingsSectionDivider()

                    SettingsItem(
                        icon = Icons.Rounded.Code,
                        title = stringResource(R.string.settings_github),
                        onClick = {
                            try {
                                uriHandler.openUri(githubUrl)
                            } catch (_: Exception) {
                                println("Could not open URL: $githubUrl")
                            }
                        }
                    )
                }
            }
        }

        if (showDialog) {
            WeightStepsDialog(
                weightSteps = settings.weightSteps,
                onAddStep = { onSettingsChange { copy(weightSteps = weightSteps + it) } },
                onRemoveStep = { onSettingsChange { copy(weightSteps = weightSteps - it) } },
                onDismiss = { showDialog = false }
            )
        }
    }
}
