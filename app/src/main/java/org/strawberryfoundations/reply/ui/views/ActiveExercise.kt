package org.strawberryfoundations.reply.ui.views

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedTextField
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
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.Check
import org.strawberryfoundations.material.symbols.filled.Weight
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.stats.PrHit
import org.strawberryfoundations.reply.core.stats.ProgressionAdvisor
import org.strawberryfoundations.reply.core.stats.ProgressionReason
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.core.util.formatDuration
import org.strawberryfoundations.reply.room.entities.ExerciseType
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.entities.getSetTypeStringResource
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.ui.composable.RepsInputDialog
import org.strawberryfoundations.reply.ui.composable.StopActiveExerciseDialog
import org.strawberryfoundations.reply.ui.composable.ToolbarAction
import org.strawberryfoundations.reply.ui.composable.WeightStepper
import org.strawberryfoundations.reply.ui.theme.customFont

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ActiveExercise(
    sessionId: Long,
    settings: AppSettings,
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
    onSessionComplete: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale

    val session by SessionManager.currentSession.collectAsState()
    val elapsedSeconds by SessionManager.elapsedSeconds.collectAsState()
    val restTimeRemaining by SessionManager.restTimeRemaining.collectAsState()
    val activeRoutine by SessionManager.activeRoutine.collectAsState()

    val exercises by viewModel.trainings.collectAsState()
    val archivedExercises by viewModel.archivedTrainings.collectAsState()
    val allExercises = remember(exercises, archivedExercises) { exercises + archivedExercises }

    val exerciseId = session?.exerciseId ?: sessionId
    val currentExercise = remember(exerciseId, allExercises) {
        allExercises.firstOrNull { it.id == exerciseId }
    }

    val previousSessions by sessionViewModel.getSessionsByExercise(exerciseId).collectAsState()
    val previousCompleted = remember(previousSessions, session?.id) {
        previousSessions.filter {
            it.id != session?.id && it.status == SessionStatus.COMPLETED && it.deletedAt == null
        }
    }
    val exerciseSummary = remember(previousCompleted) {
        WorkoutStats.computeExerciseSummary(previousCompleted)
    }
    val weightSuggestion = remember(currentExercise, previousCompleted, settings.weightSteps) {
        currentExercise?.let {
            ProgressionAdvisor.suggestNextWeight(
                exercise = it,
                sessions = previousCompleted,
                weightSteps = settings.weightSteps
            )
        }
    }

    var showRepsDialog by remember { mutableStateOf(false) }
    var editingSet by remember { mutableStateOf<WorkoutSet?>(null) }
    var showStopDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var recentPrHit by remember { mutableStateOf<PrHit?>(null) }

    var localWeight by remember { mutableDoubleStateOf(session?.currentWeight ?: 0.0) }

    LaunchedEffect(session?.id, session?.currentWeight) {
        session?.currentWeight?.let { localWeight = it }
    }

    LaunchedEffect(recentPrHit) {
        if (recentPrHit != null) {
            delay(5000L)
            recentPrHit = null
        }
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
        WorkoutSetJson.decode(setsHistoryJson)
    }
    val lastReps = setsHistory.lastOrNull()?.reps
        ?: exerciseSummary.lastSessionSets.lastOrNull()?.reps
        ?: 10

    val lastSessionSummaryText = remember(exerciseSummary, currentExercise.weightUnit, locale) {
        val last = exerciseSummary.lastSession ?: return@remember null
        val repsPreview = exerciseSummary.lastSessionSets
            .take(5)
            .joinToString("/") { it.reps.toString() }
        val w = "${formatWeightValue(last.currentWeight, locale)} ${currentExercise.weightUnit}"
        if (repsPreview.isNotBlank()) "$w · $repsPreview" else w
    }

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
                actions = {
                    IconButton(onClick = { showNotesDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = stringResource(R.string.session_notes),
                            tint = if (session?.notes.isNullOrBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                    }
                }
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
                // Routine progress header
                val routine = activeRoutine
                if (routine != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = routine.plan.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(
                                        R.string.routine_progress,
                                        routine.currentIndex + 1,
                                        routine.exercises.size
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            TextButton(
                                onClick = {
                                    val next = SessionManager.advanceRoutine(context)
                                    if (next == null) {
                                        onSessionComplete()
                                    }
                                }
                            ) {
                                Text(
                                    text = if (routine.hasNext) {
                                        stringResource(R.string.next_exercise, routine.nextExercise?.name.orEmpty())
                                    } else {
                                        stringResource(R.string.finish_routine)
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // PR celebration banner
                AnimatedVisibility(
                    visible = recentPrHit != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    val pr = recentPrHit
                    if (pr != null) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onTertiary
                                )
                                Text(
                                    text = if (pr.isMaxWeightPr) {
                                        stringResource(R.string.new_pr_weight)
                                    } else {
                                        stringResource(
                                            R.string.new_pr_1rm,
                                            "${formatWeightValue(pr.estimated1Rm, locale)} ${currentExercise.weightUnit}"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiary
                                )
                            }
                        }
                    }
                }

                // Timer Display
                TimerCard(
                    elapsedSeconds = elapsedSeconds,
                    isPaused = isPaused
                )

                // Last Session reference banner
                if (lastSessionSummaryText != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.last_session_ref, lastSessionSummaryText),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Smart progression suggestion banner (1-tap apply)
                if (weightSuggestion != null && localWeight + 0.01 < weightSuggestion.suggestedWeight) {
                    val reasonText = when (weightSuggestion.reason) {
                        ProgressionReason.LOW_RPE_MASTERY -> stringResource(R.string.progression_reason_low_rpe)
                        ProgressionReason.HIGH_REP_MASTERY -> stringResource(R.string.progression_reason_high_reps)
                        ProgressionReason.CONSISTENT_COMPLETION -> stringResource(R.string.progression_reason_consistent)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(
                                        R.string.progression_suggest_weight,
                                        formatWeightValue(weightSuggestion.suggestedWeight, locale),
                                        formatWeightValue(weightSuggestion.increment, locale)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reasonText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(
                                onClick = {
                                    if (settings.useHapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                    localWeight = weightSuggestion.suggestedWeight
                                    SessionManager.updateWeight(weightSuggestion.suggestedWeight)
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.progression_apply),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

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
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Weight Control Card (for weighted & bodyweight+added weight exercises)
                if (currentExercise.exerciseType == ExerciseType.WEIGHT_REPS ||
                    currentExercise.exerciseType == ExerciseType.BODYWEIGHT_REPS
                ) {
                    WeightCard(
                        currentWeight = localWeight,
                        weightUnit = currentExercise.weightUnit,
                        onWeightChange = { newWeight ->
                            localWeight = newWeight
                            SessionManager.updateWeight(newWeight)
                        },
                        settings = settings
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                SetsHistoryCard(
                    sets = setsHistory,
                    weightUnit = currentExercise.weightUnit,
                    onEditSet = { set -> editingSet = set },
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

    // Add new set dialog
    if (showRepsDialog) {
        RepsInputDialog(
            onDismiss = { showRepsDialog = false },
            onConfirm = { result ->
                if (settings.useHapticFeedback) {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                }
                val newSetPreview = WorkoutSet(
                    setNumber = setsHistory.size + 1,
                    weight = localWeight,
                    reps = result.reps,
                    setType = result.setType,
                    rpe = result.rpe,
                    durationSeconds = result.durationSeconds,
                    distanceMeters = result.distanceMeters
                )
                val prHit = WorkoutStats.detectNewPersonalRecord(
                    newSet = newSetPreview,
                    previousCompletedSessions = previousCompleted,
                    currentSessionPreviousSets = setsHistory
                )
                if (prHit != null) {
                    recentPrHit = prHit
                }

                SessionManager.completeSet(
                    reps = result.reps,
                    setType = result.setType,
                    rpe = result.rpe,
                    durationSeconds = result.durationSeconds,
                    distanceMeters = result.distanceMeters
                )
                showRepsDialog = false
                if (settings.autoStartRestTimer) {
                    SessionManager.startRest(settings.defaultRestSeconds)
                }
            },
            initialReps = lastReps,
            initialWeight = localWeight,
            exerciseType = currentExercise.exerciseType,
            isEdit = false,
            useHapticFeedback = settings.useHapticFeedback
        )
    }

    // Edit existing set dialog
    val setBeingEdited = editingSet
    if (setBeingEdited != null) {
        RepsInputDialog(
            onDismiss = { editingSet = null },
            onConfirm = { result ->
                SessionManager.editSet(
                    setNumber = setBeingEdited.setNumber,
                    weight = result.weight,
                    reps = result.reps,
                    setType = result.setType,
                    rpe = result.rpe,
                    durationSeconds = result.durationSeconds,
                    distanceMeters = result.distanceMeters
                )
                editingSet = null
            },
            initialReps = setBeingEdited.reps,
            initialWeight = setBeingEdited.weight,
            initialSetType = setBeingEdited.setType,
            initialRpe = setBeingEdited.rpe,
            initialDurationSeconds = setBeingEdited.durationSeconds,
            initialDistanceMeters = setBeingEdited.distanceMeters,
            exerciseType = currentExercise.exerciseType,
            isEdit = true,
            useHapticFeedback = settings.useHapticFeedback
        )
    }

    // Session notes dialog
    if (showNotesDialog) {
        var noteDraft by remember(session?.notes) { mutableStateOf(session?.notes.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text(stringResource(R.string.session_notes)) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text(stringResource(R.string.session_notes_hint)) },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        SessionManager.updateNotes(noteDraft.trim())
                        showNotesDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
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
    val timeString = formatDuration(elapsedSeconds)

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
                .padding(horizontal = 20.dp, vertical = 14.dp),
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

            Spacer(modifier = Modifier.height(4.dp))

            AnimatedContent(
                targetState = isPaused,
                label = "timerPauseState"
            ) { paused ->
                Text(
                    text = timeString,
                    style = customFont.numeralMedium,
                    fontSize = 44.sp,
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
                .padding(horizontal = 20.dp, vertical = 12.dp),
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
                .padding(horizontal = 16.dp, vertical = 14.dp),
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

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${formatWeightValue(currentWeight, locale)} $weightUnit",
                style = customFont.numeralMedium,
                fontSize = 32.sp,
                color = MaterialTheme.colorScheme.secondary
            )

            Spacer(modifier = Modifier.height(10.dp))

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
    onEditSet: (WorkoutSet) -> Unit,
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
                            onEdit = { onEditSet(set) },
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
    onEdit: () -> Unit,
    onRemove: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onEdit),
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
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${stringResource(R.string.set)} $actualSetNumber",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "${formatWeightValue(set.weight, locale)} $weightUnit × ${set.reps} ${stringResource(R.string.reps_unit)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
                if (set.setType != SetType.WORKING || set.rpe != null || set.durationSeconds != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (set.setType != SetType.WORKING) {
                            Text(
                                text = getSetTypeStringResource(set.setType),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        set.rpe?.let { rpeVal ->
                            Text(
                                text = "RPE $rpeVal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        set.durationSeconds?.let { sec ->
                            Text(
                                text = "${sec}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.edit_set),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(36.dp)) {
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
}
