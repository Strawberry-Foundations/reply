package org.strawberryfoundations.reply.ui.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.serialization.json.Json
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.Weight
import org.strawberryfoundations.material.symbols.outlined.Delete
import org.strawberryfoundations.material.symbols.outlined.Edit
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.entities.getExerciseGroupStringResource
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.ui.composable.DeleteExerciseDialog
import org.strawberryfoundations.reply.ui.composable.EditExerciseDialog
import org.strawberryfoundations.reply.ui.composable.ExerciseProgressGraph
import org.strawberryfoundations.reply.ui.composable.ExerciseVolumeGraph
import org.strawberryfoundations.reply.ui.composable.StatCard
import org.strawberryfoundations.reply.ui.composable.ToolbarAction
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.ui.composable.WeightStepper
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExerciseDetail(
    exercise: Exercise,
    exerciseViewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
    onStartTraining: (Exercise) -> Unit,
    settings: AppSettings,
    onExerciseDelete: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale

    var showEditSheet by remember { mutableStateOf(false) }
    var startTraining by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var trainingToDelete by remember { mutableStateOf<Exercise?>(null) }

    val workoutSessions = sessionViewModel.allSessions.collectAsState(initial = emptyList())
    val exerciseSessions = remember(workoutSessions.value, exercise.id) {
        workoutSessions.value.filter { it.exerciseId == exercise.id }
    }
    val completedSessions = remember(exerciseSessions) {
        exerciseSessions.filter { it.status == SessionStatus.COMPLETED }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            // Exercise header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = MaterialShapes.VerySunny.toShape(),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = getExerciseGroupEmoji(exercise.group),
                            fontSize = 22.sp
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.displayMedium,
                        fontSize = 24.sp
                    )
                    if (!exercise.altName.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Label,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = exercise.altName.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Group badge
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = getExerciseGroupStringResource(exercise.group),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (exercise.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = exercise.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            if (completedSessions.isNotEmpty()) {
                val bestWeight = completedSessions.maxOf { it.currentWeight }
                val lastSession = completedSessions.maxByOrNull { it.startedAt }
                val avgWeight = completedSessions.map { it.currentWeight }.average()
                val totalSets = completedSessions.sumOf { it.setsCompleted }
                val totalSessions = completedSessions.size

                val totalVolume = completedSessions.sumOf { session ->
                    val sets = try {
                        Json.decodeFromString<List<WorkoutSet>>(session.setsHistory)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    sets.sumOf { workoutSet -> workoutSet.weight * workoutSet.reps }
                }
                val avgVolume = if (totalSessions > 0) totalVolume / totalSessions else 0.0

                val recentSessions = completedSessions.sortedByDescending { it.startedAt }.take(5)
                val trendIcon = if (recentSessions.size >= 2) {
                    val newest = recentSessions.first().currentWeight
                    val oldest = recentSessions.last().currentWeight
                    when {
                        newest > oldest -> Icons.AutoMirrored.Rounded.TrendingUp
                        newest < oldest -> Icons.AutoMirrored.Rounded.TrendingDown
                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                    }
                } else {
                    Icons.AutoMirrored.Rounded.TrendingFlat
                }
                val trendLabel = if (recentSessions.size >= 2) {
                    val newest = recentSessions.first().currentWeight
                    val oldest = recentSessions.last().currentWeight
                    when {
                        newest > oldest -> stringResource(R.string.trend_rising)
                        newest < oldest -> stringResource(R.string.trend_falling)
                        else -> stringResource(R.string.trend_stable)
                    }
                } else {
                    stringResource(R.string.trend_insufficient_data)
                }

                // 4 primary KPIs with cohesive Material 3 colors
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        label = stringResource(R.string.best_performance),
                        value = "${formatWeightValue(bestWeight, locale)} ${exercise.weightUnit}",
                        vectorIcon = Icons.Rounded.EmojiEvents,
                        shapeColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = stringResource(R.string.last_session),
                        value = "${formatWeightValue(lastSession?.currentWeight ?: exercise.weight ?: 0.0, locale)} ${exercise.weightUnit}",
                        vectorIcon = Icons.Rounded.Schedule,
                        shapeColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        label = stringResource(R.string.average),
                        value = "${formatWeightValue(avgWeight, locale)} ${exercise.weightUnit}",
                        vectorIcon = Icons.AutoMirrored.Rounded.ShowChart,
                        shapeColor = MaterialTheme.colorScheme.tertiaryContainer,
                        iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = stringResource(R.string.trend),
                        value = trendLabel,
                        vectorIcon = trendIcon,
                        shapeColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        iconTint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Compact secondary summary card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            CompactMetric(
                                label = stringResource(R.string.total_sessions),
                                value = "$totalSessions",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetric(
                                label = stringResource(R.string.total_sets),
                                value = "$totalSets",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            CompactMetric(
                                label = stringResource(R.string.total_volume),
                                value = "${String.format(locale, "%d", totalVolume.roundToLong())} ${exercise.weightUnit}",
                                modifier = Modifier.weight(1f)
                            )
                            CompactMetric(
                                label = stringResource(R.string.avg_volume),
                                value = "${String.format(locale, "%d", avgVolume.roundToLong())} ${exercise.weightUnit}",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                if (completedSessions.size >= 2) {
                    Text(
                        text = stringResource(R.string.weight_progress),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ExerciseProgressGraph(
                        exerciseSessions = exerciseSessions,
                        unitLabel = exercise.weightUnit
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = stringResource(R.string.volume_progress),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ExerciseVolumeGraph(
                        exerciseSessions = exerciseSessions,
                        unitLabel = exercise.weightUnit
                    )
                } else {
                    SingleSessionChartHint()
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        label = stringResource(R.string.best_performance),
                        value = "— ${exercise.weightUnit}",
                        vectorIcon = Icons.Rounded.EmojiEvents,
                        shapeColor = MaterialTheme.colorScheme.primaryContainer,
                        iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        label = stringResource(R.string.last_performance),
                        value = "${formatWeightValue(exercise.weight ?: 0.0, locale)} ${exercise.weightUnit}",
                        vectorIcon = Icons.Rounded.FitnessCenter,
                        shapeColor = MaterialTheme.colorScheme.secondaryContainer,
                        iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                SingleSessionChartHint()
            }

            Spacer(modifier = Modifier.height(120.dp))
        }

        val cardColor = hexToColor(exercise.color)
        val textColor = remember(cardColor) {
            if (cardColor.luminance() > 0.5f) Color.Black else Color.White
        }

        HorizontalFloatingToolbar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
                .zIndex(1f),
            expanded = true,
            colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
            expandedShadowElevation = 6.dp,
            floatingActionButton = {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = TooltipAnchorPosition.Above
                    ),
                    tooltip = { PlainTooltip { Text(text = stringResource(R.string.start_exercise)) } },
                    state = rememberTooltipState(),
                ) {
                    FloatingToolbarDefaults.VibrantFloatingActionButton(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            startTraining = true
                        },
                        containerColor = cardColor,
                        contentColor = textColor
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(R.string.start_exercise)
                        )
                    }
                }
            }
        ) {
            ToolbarAction(
                icon = MaterialSymbols.Outlined.Delete,
                description = stringResource(R.string.delete_training),
                onClick = {
                    trainingToDelete = exercise
                    showDeleteDialog = true
                    if (settings.useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    }
                },
                tint = MaterialTheme.colorScheme.error
            )

            ToolbarAction(
                icon = Icons.Rounded.Archive,
                description = stringResource(R.string.archive),
                onClick = {
                    if (settings.useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    }
                    exerciseViewModel.setArchived(exercise.id, true)
                    onExerciseDelete()
                }
            )

            ToolbarAction(
                icon = Icons.Rounded.History,
                description = stringResource(R.string.show_history),
                onClick = { showHistorySheet = true }
            )

            ToolbarAction(
                icon = MaterialSymbols.Outlined.Edit,
                description = stringResource(R.string.edit_exercise),
                onClick = { showEditSheet = true }
            )
        }
    }

    if (startTraining) {
        ModalBottomSheet(
            onDismissRequest = { startTraining = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            StartTrainingContent(
                exercise = exercise,
                settings = settings,
                onStartConfirm = { exerciseToStart, startWeight ->
                    if (startWeight != (exercise.weight ?: 0.0)) {
                        exerciseViewModel.update(exercise.copy(weight = startWeight))
                    }
                    onStartTraining(exerciseToStart)
                    startTraining = false
                }
            )
        }
    }

    if (showEditSheet) {
        EditExerciseDialog(
            exercise = exercise,
            onSave = { updatedExercise ->
                exerciseViewModel.update(updatedExercise)
                showEditSheet = false
            },
            onDismiss = { showEditSheet = false },
            settings = settings
        )
    }

    if (showDeleteDialog && trainingToDelete != null) {
        DeleteExerciseDialog(
            exercise = trainingToDelete!!,
            onConfirm = {
                exerciseViewModel.delete(trainingToDelete!!)
                onExerciseDelete()
            },
            onDismiss = { showDeleteDialog = false }
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            ExerciseHistoryContent(
                exercise = exercise,
                sessions = exerciseSessions,
                sessionViewModel = sessionViewModel,
            )
        }
    }
}

@Composable
private fun CompactMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SingleSessionChartHint() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(170.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(24.dp)) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ShowChart,
                    contentDescription = null,
                    modifier = Modifier.size(36.dp),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                )
                Text(
                    text = stringResource(R.string.complete_two_trainings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.to_see_progress),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StartTrainingContent(
    exercise: Exercise,
    settings: AppSettings,
    onStartConfirm: (Exercise, Double) -> Unit
) {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    var currentWeight by remember { mutableDoubleStateOf(exercise.weight ?: 0.0) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.start_training_question),
            style = MaterialTheme.typography.displayMedium,
            fontSize = 24.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            shape = MaterialShapes.VerySunny.toShape(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = getExerciseGroupEmoji(exercise.group),
                    fontSize = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = exercise.name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Filled.Weight,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "${formatWeightValue(currentWeight, locale)} ${exercise.weightUnit}",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 28.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                WeightStepper(
                    currentWeight = currentWeight,
                    weightSteps = settings.weightSteps,
                    onWeightChange = { currentWeight = it },
                    useHapticFeedback = settings.useHapticFeedback,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                SessionManager.startSession(
                    context = context,
                    exerciseId = exercise.id,
                    weight = currentWeight
                )
                onStartConfirm(exercise, currentWeight)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.start_session),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}
