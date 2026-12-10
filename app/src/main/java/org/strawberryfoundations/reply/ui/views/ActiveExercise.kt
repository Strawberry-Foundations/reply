package org.strawberryfoundations.reply.ui.views

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.Check
import org.strawberryfoundations.material.symbols.filled.Weight
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.ui.composable.RepsInputDialog
import org.strawberryfoundations.reply.ui.composable.StopActiveExerciseDialog
import org.strawberryfoundations.reply.ui.composable.ToolbarAction
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.ui.composable.WeightStepper
import org.strawberryfoundations.reply.ui.theme.customFont

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActiveExercise(
    sessionId: Long,
    settings: AppSettings,
    viewModel: ExerciseViewModel = viewModel(),
    onSessionComplete: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val session by SessionManager.currentSession.collectAsState()
    val elapsedSeconds by SessionManager.elapsedSeconds.collectAsState()
    val restTimeRemaining by SessionManager.restTimeRemaining.collectAsState()

    val exercises by viewModel.trainings.collectAsState()

    val exerciseId = session?.exerciseId
    val currentExercise = remember(exerciseId, exercises) {
        exerciseId?.let { id -> exercises.firstOrNull { it.id == id } }
    }

    var showRepsDialog by remember { mutableStateOf(false) }
    var showStopDialog by remember { mutableStateOf(false) }

    var localWeight by remember { mutableDoubleStateOf(session?.currentWeight ?: 0.0) }

    LaunchedEffect(session?.id, session?.currentWeight) {
        session?.currentWeight?.let { localWeight = it }
    }

    LaunchedEffect(Unit) {
        SessionManager.bindService(context)
    }

    var hasCompletedSession by remember { mutableStateOf(false) }
    LaunchedEffect(session?.status) {
        val status = session?.status
        if (!hasCompletedSession && (status == SessionStatus.COMPLETED || status == SessionStatus.CANCELLED)) {
            hasCompletedSession = true
            delay(400)
            onSessionComplete()
        }
    }

    if (session == null || currentExercise == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val isPaused = session?.status == SessionStatus.PAUSED
    val isResting = restTimeRemaining > 0

    val setsHistoryJson = session?.setsHistory ?: "[]"
    val setsHistory = remember(setsHistoryJson) {
        try {
            Json.decodeFromString<List<WorkoutSet>>(setsHistoryJson)
        } catch (_: Exception) {
            emptyList()
        }
    }
    val lastReps = setsHistory.lastOrNull()?.reps ?: 10

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = MaterialShapes.VerySunny.toShape(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = getExerciseGroupEmoji(currentExercise.group),
                                    fontSize = 18.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = currentExercise.name,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Timer Display
                TimerCard(
                    elapsedSeconds = elapsedSeconds,
                    isPaused = isPaused
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Rest Timer Card (animated in/out when resting)
                AnimatedVisibility(
                    visible = isResting,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        RestTimerCard(
                            restTimeRemaining = restTimeRemaining,
                            totalRestSeconds = (session?.restTimerSeconds ?: settings.defaultRestSeconds)
                                .coerceAtLeast(restTimeRemaining),
                            onAddRest = { SessionManager.addRestTime(15) },
                            onSkipRest = { SessionManager.skipRest() }
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Weight Control Card
                WeightCard(
                    currentWeight = localWeight,
                    weightUnit = currentExercise.weightUnit,
                    onWeightChange = { newWeight ->
                        localWeight = newWeight
                        SessionManager.updateWeight(newWeight)
                    },
                    settings = settings
                )

                Spacer(modifier = Modifier.height(12.dp))

                SetsHistoryCard(
                    sets = setsHistory,
                    weightUnit = currentExercise.weightUnit,
                    onRemoveSet = { setNumber ->
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        }
                        SessionManager.removeSet(setNumber)
                    },
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.height(92.dp))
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
                        tooltip = { PlainTooltip { Text(text = stringResource(R.string.finish_set)) } },
                        state = rememberTooltipState(),
                    ) {
                        FloatingToolbarDefaults.VibrantFloatingActionButton(
                            onClick = { showRepsDialog = true }
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Default.Check,
                                contentDescription = stringResource(R.string.finish_set)
                            )
                        }
                    }
                }
            ) {
                ToolbarAction(
                    icon = Icons.Rounded.Stop,
                    description = stringResource(R.string.stop_training),
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Reject)
                        }
                        showStopDialog = true
                    },
                    tint = MaterialTheme.colorScheme.error
                )

                ToolbarAction(
                    icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                    description = if (isPaused) stringResource(R.string.s_continue) else stringResource(R.string.pause),
                    onClick = {
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        if (isPaused) {
                            SessionManager.resumeSession(context)
                        } else {
                            SessionManager.pauseSession(context)
                        }
                    }
                )
            }
        }
    }

    if (showRepsDialog) {
        RepsInputDialog(
            onDismiss = { showRepsDialog = false },
            onConfirm = { reps ->
                if (settings.useHapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                SessionManager.completeSet(reps)
                showRepsDialog = false
                if (settings.autoStartRestTimer) {
                    SessionManager.startRest(settings.defaultRestSeconds)
                }
            },
            initialReps = lastReps,
            useHapticFeedback = settings.useHapticFeedback
        )
    }

    if (showStopDialog) {
        StopActiveExerciseDialog(
            context = context,
            onConfirm = { onSessionComplete() },
            onDismiss = { showStopDialog = false }
        )
    }
}

@Composable
private fun TimerCard(
    elapsedSeconds: Long,
    isPaused: Boolean
) {
    val locale = LocalLocale.current.platformLocale
    val hours = elapsedSeconds / 3600
    val minutes = (elapsedSeconds % 3600) / 60
    val seconds = elapsedSeconds % 60

    val timeString = if (hours > 0) {
        String.format(locale, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(locale, "%02d:%02d", minutes, seconds)
    }

    val containerColor = if (isPaused) {
        MaterialTheme.colorScheme.tertiaryContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val onContainerColor = if (isPaused) {
        MaterialTheme.colorScheme.onTertiaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }
    val accentColor = if (isPaused) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.Pause else Icons.Rounded.Timer,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = accentColor
                )
                Text(
                    text = stringResource(
                        if (isPaused) R.string.training_paused else R.string.training_time
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = onContainerColor
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            AnimatedContent(
                targetState = isPaused,
                label = "timerPauseState"
            ) { paused ->
                Text(
                    text = timeString,
                    style = customFont.numeralMedium,
                    fontSize = 46.sp,
                    color = if (paused) accentColor.copy(alpha = 0.8f) else accentColor
                )
            }
        }
    }
}

@Composable
private fun RestTimerCard(
    restTimeRemaining: Int,
    totalRestSeconds: Int,
    onAddRest: () -> Unit,
    onSkipRest: () -> Unit
) {
    val progress = remember(restTimeRemaining, totalRestSeconds) {
        val denom = totalRestSeconds.coerceAtLeast(1).toFloat()
        (restTimeRemaining / denom).coerceIn(0f, 1f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = stringResource(R.string.rest),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }

                Text(
                    text = "${restTimeRemaining}s",
                    style = customFont.numeralMedium,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.tertiary,
                trackColor = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.15f),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onAddRest) {
                    Text(
                        text = stringResource(R.string.add_rest_time),
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onSkipRest) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.skip_rest),
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun WeightCard(
    currentWeight: Double,
    weightUnit: String,
    onWeightChange: (Double) -> Unit,
    settings: AppSettings
) {
    val locale = LocalLocale.current.platformLocale

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = MaterialSymbols.Filled.Weight,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = stringResource(R.string.current_weight),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "${formatWeightValue(currentWeight, locale)} $weightUnit",
                style = customFont.numeralMedium,
                fontSize = 34.sp,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            WeightStepper(
                currentWeight = currentWeight,
                weightSteps = settings.weightSteps,
                onWeightChange = onWeightChange,
                useHapticFeedback = settings.useHapticFeedback,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                accentColor = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
private fun SetsHistoryCard(
    sets: List<WorkoutSet>,
    weightUnit: String,
    onRemoveSet: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.completed_sets, sets.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (sets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_sets_completed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    itemsIndexed(
                        items = sets.reversed(),
                        key = { _, set -> set.setNumber }
                    ) { index, set ->
                        SetHistoryItem(
                            set = set,
                            actualSetNumber = sets.size - index,
                            weightUnit = weightUnit,
                            onRemove = { onRemoveSet(set.setNumber) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetHistoryItem(
    set: WorkoutSet,
    actualSetNumber: Int,
    weightUnit: String,
    onRemove: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = actualSetNumber.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column {
                    Text(
                        text = "${formatWeightValue(set.weight, locale)} $weightUnit",
                        style = customFont.numeralMedium,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${set.reps} ${stringResource(R.string.reps_unit)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.delete_set),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
