package org.strawberryfoundations.wear.reply.ui.views

import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NetworkPing
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.ResetSettings
import org.strawberryfoundations.material.symbols.filled.Weight
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.getAppVersion
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.sync.DataSyncSender
import org.strawberryfoundations.wear.reply.ui.composable.WeightStepDialog

@Composable
fun SettingsSectionTitle(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    useTopPadding: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 2.dp, top = if (useTopPadding) 8.dp else 0.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsSwitchButton(
    title: String,
    description: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    transformation: SurfaceTransformation? = null
) {
    SwitchButton(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.fillMaxWidth(),
        transformation = transformation,
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(20.dp),
            )
        },
        secondaryLabel = {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.displaySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingsView(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    onNavigateToChangelog: () -> Unit,
    onNavigateToUrlQrCode: (Int) -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()
    val haptic = LocalHapticFeedback.current
    var showWeightStepInput by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var stepToDelete by remember { mutableStateOf<Double?>(null) }

    if (showWeightStepInput) {
        WeightStepDialog(
            currentSteps = settings.weightSteps,
            onDismiss = { showWeightStepInput = false },
            onAdd = { newStep ->
                if (settings.useHapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                onSettingsChange { copy(weightSteps = weightSteps + newStep) }
                showWeightStepInput = false
            },
            useHapticFeedback = settings.useHapticFeedback,
        )
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            visible = true,
            onDismissRequest = { showResetConfirmDialog = false },
            transformationSpec = transformationSpec,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.reset_settings),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.reset_settings_confirm),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                AlertDialogDefaults.ConfirmButton(
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onSettingsChange { AppSettings() }
                        showResetConfirmDialog = false
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                )
            },
            dismissButton = {
                AlertDialogDefaults.DismissButton(
                    onClick = { showResetConfirmDialog = false }
                )
            }
        )
    }

    stepToDelete?.let { step ->
        AlertDialog(
            visible = true,
            onDismissRequest = { stepToDelete = null },
            transformationSpec = transformationSpec,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.delete_weight_step_title),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.delete_weight_step_confirm, formatWeightValue(step)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                AlertDialogDefaults.ConfirmButton(
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onSettingsChange { copy(weightSteps = weightSteps - step) }
                        stepToDelete = null
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                )
            },
            dismissButton = {
                AlertDialogDefaults.DismissButton(
                    onClick = { stepToDelete = null }
                )
            }
        )
    }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    if (settings.useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    showResetConfirmDialog = true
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
                        imageVector = MaterialSymbols.Default.ResetSettings,
                        contentDescription = stringResource(R.string.reset)
                    )
                    Text(
                        text = stringResource(R.string.reset),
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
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
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.settings),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.settings),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Appearance Section
            item {
                val sectionTransformation = SurfaceTransformation(transformationSpec)
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_appearance),
                    icon = Icons.Rounded.ColorLens,
                    useTopPadding = false,
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .graphicsLayer {
                            with(sectionTransformation) { applyContentTransformation() }
                        }
                )
            }

            item {
                SettingsSwitchButton(
                    title = stringResource(R.string.dynamic_colors_title),
                    description = stringResource(R.string.dynamic_colors_description),
                    icon = Icons.Rounded.Palette,
                    checked = settings.useDynamicColors,
                    onCheckedChange = { checked ->
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        onSettingsChange { copy(useDynamicColors = checked) }
                    },
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            // Interaction Section
            item {
                val sectionTransformation = SurfaceTransformation(transformationSpec)
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_interaction),
                    icon = Icons.Rounded.TouchApp,
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .graphicsLayer {
                            with(sectionTransformation) { applyContentTransformation() }
                        }
                )
            }

            item {
                SettingsSwitchButton(
                    title = stringResource(R.string.haptic_feedback_title),
                    description = stringResource(R.string.haptic_feedback_description),
                    icon = Icons.Rounded.Vibration,
                    checked = settings.useHapticFeedback,
                    onCheckedChange = { checked ->
                        if (checked) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onSettingsChange { copy(useHapticFeedback = checked) }
                    },
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            // Workout Section
            item {
                val sectionTransformation = SurfaceTransformation(transformationSpec)
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_workout),
                    icon = Icons.Rounded.FitnessCenter,
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .graphicsLayer {
                            with(sectionTransformation) { applyContentTransformation() }
                        }
                )
            }

            item {
                SettingsSwitchButton(
                    title = stringResource(R.string.auto_rest_timer_title),
                    description = stringResource(R.string.auto_rest_timer_description),
                    icon = Icons.Rounded.Timer,
                    checked = settings.autoStartRestTimer,
                    onCheckedChange = { checked ->
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        onSettingsChange { copy(autoStartRestTimer = checked) }
                    },
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            item {
                SettingsSwitchButton(
                    title = stringResource(R.string.auto_update_weight_title),
                    description = stringResource(R.string.auto_update_weight_description),
                    icon = Icons.AutoMirrored.Rounded.TrendingUp,
                    checked = settings.autoUpdateExerciseWeight,
                    onCheckedChange = { checked ->
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        onSettingsChange { copy(autoUpdateExerciseWeight = checked) }
                    },
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            item {
                SettingsSwitchButton(
                    title = stringResource(R.string.auto_sync_title),
                    description = stringResource(R.string.auto_sync_description),
                    icon = Icons.Rounded.AutoAwesome,
                    checked = settings.autoSyncEnabled,
                    onCheckedChange = { checked ->
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        onSettingsChange { copy(autoSyncEnabled = checked) }
                    },
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec)
                )
            }

            item {
                val restDurations = remember { listOf(45, 60, 90, 120, 180) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.rest_duration_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        restDurations.forEach { seconds ->
                            val selected = settings.defaultRestSeconds == seconds
                            FilledTonalButton(
                                onClick = {
                                    if (settings.useHapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    onSettingsChange { copy(defaultRestSeconds = seconds) }
                                },
                                colors = if (selected) {
                                    ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                }
                            ) {
                                Text(
                                    text = "${seconds}s",
                                    style = MaterialTheme.typography.numeralSmall
                                )
                            }
                        }
                    }
                }
            }

            // Weight Steps Section
            item {
                val sectionTransformation = SurfaceTransformation(transformationSpec)
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_weight_steps),
                    icon = MaterialSymbols.Filled.Weight,
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .graphicsLayer {
                            with(sectionTransformation) { applyContentTransformation() }
                        }
                )
            }

            item {
                val sortedSteps = remember(settings.weightSteps) { settings.weightSteps.sorted() }
                val canDeleteStep = sortedSteps.size > 1

                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sortedSteps.forEach { step ->
                        FilledTonalButton(
                            enabled = canDeleteStep,
                            onClick = {
                                if (settings.useHapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                stepToDelete = step
                            },
                            colors = ButtonDefaults.filledTonalButtonColors()
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = formatWeightValue(step),
                                    style = MaterialTheme.typography.numeralMedium
                                )
                                if (canDeleteStep) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.delete),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            showWeightStepInput = true
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.add),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // About Section
            item {
                val sectionTransformation = SurfaceTransformation(transformationSpec)
                SettingsSectionTitle(
                    title = stringResource(R.string.settings_section_about),
                    icon = Icons.Default.Info,
                    modifier = Modifier
                        .transformedHeight(this, transformationSpec)
                        .graphicsLayer {
                            with(sectionTransformation) { applyContentTransformation() }
                        }
                )
            }

            item {
                val appVersion = remember { getAppVersion(context) }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_launcher),
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_motto),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.about_version, appVersion),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.about_copyright),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.about_all_rights_reserved),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.stbfnds),
                            contentDescription = null,
                            modifier = Modifier
                                .size(28.dp)
                                .padding(end = 4.dp)
                        )
                        Text(
                            text = "#stbfnds",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "Progress is the answer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onNavigateToChangelog()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Newspaper,
                            contentDescription = null
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.whats_new),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        DataSyncSender.sendPing(context)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.NetworkPing,
                            contentDescription = null
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.ping_test),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                        onNavigateToUrlQrCode(R.drawable.github_qrcode)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                    transformation = SurfaceTransformation(transformationSpec),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                    icon = {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                        )
                    }
                ) {
                    Text(
                        text = stringResource(R.string.github_repository),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
