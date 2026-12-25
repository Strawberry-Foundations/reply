package org.strawberryfoundations.wear.reply.ui.views

import android.content.Context
import android.os.VibrationEffect
import android.os.VibratorManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerDefaults
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.ButtonGroup
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.Check
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.stats.PrHit
import org.strawberryfoundations.reply.core.stats.ProgressionAdvisor
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.core.util.Cookie9Shape
import org.strawberryfoundations.reply.core.util.formatDuration
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson
import org.strawberryfoundations.reply.room.entities.formatWeight
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.entities.getSetTypeStringResource
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.wear.reply.services.RestTimerAlarmHelper
import org.strawberryfoundations.wear.reply.services.WearHeartRateMonitor
import org.strawberryfoundations.wear.reply.services.WorkoutService
import org.strawberryfoundations.wear.reply.ui.composable.RepsInputDialog
import org.strawberryfoundations.wear.reply.ui.composable.StopActiveExercise
import org.strawberryfoundations.wear.reply.ui.theme.AppColors

@Composable
fun ActiveExerciseScreen(
    exerciseId: Long,
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
    exerciseViewModel: ExerciseViewModel = viewModel(),
    settings: AppSettings,
    routineProgress: Pair<Int, Int>? = null,
    nextRoutineExerciseName: String? = null,
    onAdvanceRoutine: (() -> Unit)? = null,
    onComplete: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isLargeScreen = LocalConfiguration.current.screenWidthDp >= 220
    val page0ListState = rememberTransformingLazyColumnState()
    val page1ListState = rememberTransformingLazyColumnState()

    val exercises by exerciseViewModel.trainings.collectAsState()
    val exercise = exercises.firstOrNull { it.id == exerciseId }

    val activeSession by sessionViewModel.activeSession.collectAsState()
    val exerciseSessions by remember(exerciseId) {
        sessionViewModel.getSessionsByExercise(exerciseId)
    }.collectAsState()

    val previousCompletedSessions = remember(exerciseSessions, activeSession?.id) {
        exerciseSessions.filter {
            it.status == SessionStatus.COMPLETED && it.id != activeSession?.id
        }
    }
    val lastCompletedSession = previousCompletedSessions.firstOrNull()
    val weightSuggestion = remember(exercise, previousCompletedSessions, settings.weightSteps) {
        exercise?.let {
            ProgressionAdvisor.suggestNextWeight(
                exercise = it,
                sessions = previousCompletedSessions,
                weightSteps = settings.weightSteps
            )
        }
    }

    val currentSets = remember(activeSession?.setsHistory) {
        WorkoutSetJson.decode(activeSession?.setsHistory)
    }

    var currentWeight by remember { mutableDoubleStateOf(0.0) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var restRemainingSeconds by remember { mutableIntStateOf(0) }
    var restEndsAtMillis by remember { mutableLongStateOf(0L) }

    var showRepsDialog by remember { mutableStateOf(false) }
    var editingSetIndex by remember { mutableStateOf<Int?>(null) }
    var showStopDialog by remember { mutableStateOf(false) }
    var lastPrHit by remember { mutableStateOf<PrHit?>(null) }

    // Live heart rate monitoring via Wear Health Services
    val heartRateMonitor = remember(context) { WearHeartRateMonitor(context) }
    val currentBpm by heartRateMonitor.currentBpm.collectAsState()

    LaunchedEffect(activeSession?.id) {
        if (activeSession != null) {
            heartRateMonitor.start()
        }
    }
    DisposableEffect(heartRateMonitor) {
        onDispose {
            scope.launch { heartRateMonitor.stop() }
        }
    }

    val ambientModeManager = LocalAmbientModeManager.current
    val isAmbient = ambientModeManager?.currentAmbientMode is AmbientMode.Ambient

    val stopRest: () -> Unit = {
        restEndsAtMillis = 0L
        restRemainingSeconds = 0
        RestTimerAlarmHelper.cancelRestEndAlarm(context)
        activeSession?.let { session ->
            if (session.isResting || session.restTimerSeconds != 0) {
                val updated = session.copy(
                    isResting = false,
                    restTimerSeconds = 0,
                    updatedAt = System.currentTimeMillis()
                )
                sessionViewModel.update(updated)
                WorkoutService.updateSession(context, updated)
            }
        }
    }

    val startRest: (Int) -> Unit = { seconds ->
        val duration = seconds.coerceAtLeast(5)
        restEndsAtMillis = System.currentTimeMillis() + (duration * 1000L)
        restRemainingSeconds = duration
        RestTimerAlarmHelper.scheduleRestEndAlarm(context, duration)
        activeSession?.let { session ->
            val updated = session.copy(
                isResting = true,
                restTimerSeconds = duration,
                updatedAt = System.currentTimeMillis()
            )
            sessionViewModel.update(updated)
            WorkoutService.updateSession(context, updated)
        }
    }

    val adjustRest: (Int) -> Unit = { deltaSeconds ->
        if (restEndsAtMillis > 0L) {
            val newEnd = restEndsAtMillis + (deltaSeconds * 1000L)
            val rem = ((newEnd - System.currentTimeMillis() + 999L) / 1000L).toInt()
            if (rem <= 0) {
                stopRest()
            } else {
                restEndsAtMillis = newEnd
                restRemainingSeconds = rem
                RestTimerAlarmHelper.scheduleRestEndAlarm(context, rem)
                activeSession?.let { session ->
                    val updated = session.copy(
                        restTimerSeconds = rem,
                        updatedAt = System.currentTimeMillis()
                    )
                    sessionViewModel.update(updated)
                    WorkoutService.updateSession(context, updated)
                }
            }
        }
    }

    fun finishCurrentSession(advanceToNext: Boolean) {
        val session = activeSession ?: return
        val ex = exercise ?: return
        val now = System.currentTimeMillis()
        val elapsed = when (session.status) {
            SessionStatus.PAUSED -> session.elapsedSeconds
            else -> ((now - session.startedAt) / 1000).coerceAtLeast(0)
        }
        val isCancelled = session.setsCompleted <= 0
        val finalStatus = if (isCancelled) SessionStatus.CANCELLED else SessionStatus.COMPLETED
        val avgHr = heartRateMonitor.averageBpm()
        val completedSession = session.copy(
            status = finalStatus,
            currentWeight = currentWeight,
            endedAt = now,
            elapsedSeconds = elapsed,
            restTimerSeconds = 0,
            isResting = false,
            avgHeartRate = avgHr,
            updatedAt = now
        )
        RestTimerAlarmHelper.cancelRestEndAlarm(context)
        scope.launch { heartRateMonitor.stop() }
        sessionViewModel.update(completedSession)
        if (!isCancelled && settings.autoUpdateExerciseWeight && currentWeight != ex.weight) {
            exerciseViewModel.update(
                ex.copy(
                    weight = currentWeight,
                    updatedAt = now
                )
            )
        }
        WorkoutService.stopService(context)
        AutoSyncManager.scheduleSync(context)
        if (advanceToNext && onAdvanceRoutine != null) {
            onAdvanceRoutine()
        } else {
            onComplete()
        }
    }

    LaunchedEffect(activeSession?.id, activeSession?.currentWeight, exercise?.weight) {
        currentWeight = activeSession?.currentWeight ?: exercise?.weight ?: 0.0
    }

    LaunchedEffect(activeSession?.id, activeSession?.isResting, activeSession?.restTimerSeconds) {
        val session = activeSession
        if (session?.isResting == true && restEndsAtMillis == 0L) {
            val seconds = session.restTimerSeconds.coerceAtLeast(1)
            restEndsAtMillis = System.currentTimeMillis() + (seconds * 1000L)
            restRemainingSeconds = seconds
            RestTimerAlarmHelper.scheduleRestEndAlarm(context, seconds)
        } else if (session?.isResting != true) {
            restEndsAtMillis = 0L
            restRemainingSeconds = 0
        }
    }

    ambientModeManager?.AmbientTickEffect {
        val session = activeSession
        if (session?.status == SessionStatus.ACTIVE) {
            elapsedSeconds = ((System.currentTimeMillis() - session.startedAt) / 1000).coerceAtLeast(0)
        }
        if (session?.isResting == true && restEndsAtMillis > 0L) {
            val rem = ((restEndsAtMillis - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            restRemainingSeconds = rem
            if (rem == 0) {
                vibrateRestComplete(context)
                stopRest()
            }
        }
    }

    LaunchedEffect(activeSession, isAmbient) {
        val session = activeSession
        if (session == null) {
            elapsedSeconds = 0L
            return@LaunchedEffect
        }

        elapsedSeconds = when (session.status) {
            SessionStatus.ACTIVE -> ((System.currentTimeMillis() - session.startedAt) / 1000).coerceAtLeast(0)
            SessionStatus.PAUSED -> session.elapsedSeconds
            else -> session.elapsedSeconds
        }

        while (activeSession?.status == SessionStatus.ACTIVE && !isAmbient) {
            elapsedSeconds = ((System.currentTimeMillis() - session.startedAt) / 1000).coerceAtLeast(0)
            delay(1.seconds)
        }
    }

    LaunchedEffect(activeSession?.isResting, restEndsAtMillis, isAmbient) {
        if (activeSession?.isResting != true || restEndsAtMillis <= 0L || isAmbient) {
            return@LaunchedEffect
        }
        while (restEndsAtMillis > 0L) {
            val rem = ((restEndsAtMillis - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            restRemainingSeconds = rem
            if (rem == 0) {
                vibrateRestComplete(context)
                stopRest()
                break
            }
            delay(250.milliseconds)
        }
    }

    var hasCheckedSession by remember(exerciseId) { mutableStateOf(false) }
    LaunchedEffect(exerciseId) {
        sessionViewModel.getActiveSessionOnce()
        hasCheckedSession = true
    }

    if (exercise == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.no_data),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    if (hasCheckedSession && activeSession == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.no_active_session),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                FilledTonalButton(onClick = onComplete) {
                    Text(
                        text = stringResource(R.string.close),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
        return
    }

    // OLED Burn-in protection: subtle minute-based pixel shift in Ambient mode
    if (isAmbient) {
        val shiftStep = ((elapsedSeconds / 60L) % 4L).toInt()
        val shiftX = if (shiftStep == 1 || shiftStep == 2) 3 else -3
        val shiftY = if (shiftStep >= 2) 2 else -2
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.offset(x = shiftX.dp, y = shiftY.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = exercise.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val ambientTimerFontSize = when {
                    elapsedSeconds >= 3600 -> if (isLargeScreen) 32.sp else 26.sp
                    else -> if (isLargeScreen) 44.sp else 38.sp
                }
                Text(
                    text = formatDuration(elapsedSeconds),
                    style = MaterialTheme.typography.numeralExtraLarge,
                    fontSize = ambientTimerFontSize,
                    lineHeight = (ambientTimerFontSize.value + 4f).sp,
                    maxLines = 1,
                    softWrap = false,
                    color = Color.White
                )
                Text(
                    text = "${activeSession?.setsCompleted ?: 0} ${stringResource(R.string.sets)} · ${formatWeight(currentWeight, exercise.weightUnit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.Gray,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                currentBpm?.let { bpm ->
                    Text(
                        text = stringResource(R.string.heart_rate_bpm, bpm),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.LightGray
                    )
                }
                if (activeSession?.isResting == true && restRemainingSeconds > 0) {
                    Text(
                        text = "${stringResource(R.string.rest_timer)}: ${formatDuration(restRemainingSeconds.toLong())}",
                        style = MaterialTheme.typography.numeralMedium,
                        color = Color.LightGray
                    )
                }
            }
        }
        return
    }

    val pagerState = rememberPagerState(initialPage = 0) { 2 }

    val persistWeight: (Double) -> Unit = { newWeight ->
        val safeWeight = newWeight.coerceAtLeast(0.0)
        currentWeight = safeWeight
        activeSession?.let { session ->
            val updated = session.copy(
                currentWeight = safeWeight,
                updatedAt = System.currentTimeMillis()
            )
            sessionViewModel.update(updated)
            WorkoutService.updateSession(context, updated)
        }
    }

    HorizontalPagerScaffold(pagerState = pagerState) {
        HorizontalPager(
            state = pagerState,
            key = { it },
            flingBehavior = PagerDefaults.snapFlingBehavior(
                state = pagerState,
                maxFlingPages = 1,
                snapPositionalThreshold = PagerScaffoldDefaults.HighSnapPositionalThreshold,
                snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
            rotaryScrollableBehavior = null,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            AnimatedPage(pageIndex = page, pagerState = pagerState) {
                when (page) {
                    0 -> {
                        ScreenScaffold(scrollState = page0ListState) { paddingValues ->
                            TransformingLazyColumn(
                                state = page0ListState,
                                contentPadding = paddingValues,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (routineProgress != null) {
                                    item {
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    R.string.routine_progress,
                                                    routineProgress.first,
                                                    routineProgress.second
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }

                                item {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .border(
                                                    width = 1.5.dp,
                                                    color = MaterialTheme.colorScheme.outline,
                                                    shape = Cookie9Shape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(
                                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                                        shape = Cookie9Shape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = getExerciseGroupEmoji(exercise.group),
                                                    fontSize = 18.sp
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = exercise.name,
                                            style = MaterialTheme.typography.displayLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (lastPrHit?.isAnyPr == true) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer)
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.EmojiEvents,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                            Text(
                                                text = stringResource(R.string.new_pr_short),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }

                                item {
                                    val timerFontSize = when {
                                        elapsedSeconds >= 3600 -> if (isLargeScreen) 32.sp else 26.sp
                                        else -> if (isLargeScreen) 46.sp else 38.sp
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(24.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                            .padding(horizontal = 8.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = formatDuration(elapsedSeconds),
                                            style = MaterialTheme.typography.numeralExtraLarge,
                                            fontSize = timerFontSize,
                                            lineHeight = (timerFontSize.value + 4f).sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            color = MaterialTheme.colorScheme.primary
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = stringResource(R.string.training_time),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }

                                            currentBpm?.let { bpm ->
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Favorite,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(13.dp),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                    Text(
                                                        text = stringResource(R.string.heart_rate_bpm, bpm),
                                                        style = MaterialTheme.typography.numeralSmall,
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    if (activeSession?.isResting == true) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(MaterialTheme.colorScheme.tertiaryContainer)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Timer,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp),
                                                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                                Text(
                                                    text = stringResource(R.string.rest_timer),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                                )
                                            }
                                            Text(
                                                text = formatDuration(restRemainingSeconds.toLong()),
                                                style = MaterialTheme.typography.numeralLarge,
                                                fontSize = 28.sp,
                                                lineHeight = 32.sp,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                FilledTonalButton(
                                                    onClick = {
                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                        adjustRest(15)
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f),
                                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                ) {
                                                    Text(
                                                        text = stringResource(R.string.rest_add_15s),
                                                        style = MaterialTheme.typography.numeralMedium,
                                                        maxLines = 1
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = {
                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        }
                                                        stopRest()
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 48.dp),
                                                    colors = ButtonDefaults.filledTonalButtonColors(
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f),
                                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                                    )
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.size(3.dp))
                                                    Text(
                                                        text = stringResource(R.string.rest_skip),
                                                        style = MaterialTheme.typography.displaySmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        FilledTonalButton(
                                            onClick = {
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                }
                                                startRest(settings.defaultRestSeconds)
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Timer,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = stringResource(R.string.rest_start, settings.defaultRestSeconds),
                                                style = MaterialTheme.typography.displaySmall,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                item {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${activeSession?.setsCompleted ?: 0}",
                                            style = MaterialTheme.typography.numeralLarge,
                                            fontSize = 24.sp,
                                            lineHeight = 28.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = stringResource(R.string.sets),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (lastCompletedSession != null) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = stringResource(
                                                    R.string.last_session_summary,
                                                    formatWeight(
                                                        lastCompletedSession.currentWeight,
                                                        exercise.weightUnit
                                                    ),
                                                    lastCompletedSession.setsCompleted
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                if (nextRoutineExerciseName != null && onAdvanceRoutine != null) {
                                    item {
                                        Button(
                                            onClick = {
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                }
                                                finishCurrentSession(advanceToNext = true)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = stringResource(R.string.next_exercise, nextRoutineExerciseName),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                item {
                                    val interactionSource1 = remember { MutableInteractionSource() }
                                    val interactionSource2 = remember { MutableInteractionSource() }

                                    ButtonGroup(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val session = activeSession ?: return@Button
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                val isPaused = session.status == SessionStatus.PAUSED
                                                val now = System.currentTimeMillis()
                                                val currentElapsed = when (session.status) {
                                                    SessionStatus.ACTIVE -> ((now - session.startedAt) / 1000).coerceAtLeast(0)
                                                    SessionStatus.PAUSED -> session.elapsedSeconds
                                                    else -> session.elapsedSeconds
                                                }
                                                val newStatus =
                                                    if (isPaused) SessionStatus.ACTIVE else SessionStatus.PAUSED

                                                val updatedSession = if (isPaused) {
                                                    session.copy(
                                                        status = newStatus,
                                                        startedAt = now - (currentElapsed * 1000),
                                                        updatedAt = now
                                                    )
                                                } else {
                                                    session.copy(
                                                        status = newStatus,
                                                        elapsedSeconds = currentElapsed,
                                                        updatedAt = now
                                                    )
                                                }
                                                sessionViewModel.update(updatedSession)
                                                WorkoutService.updateSession(context, updatedSession)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .animateWidth(interactionSource1),
                                            colors = ButtonDefaults.filledTonalButtonColors(),
                                            interactionSource = interactionSource1,
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                val isPaused =
                                                    activeSession?.status == SessionStatus.PAUSED
                                                Icon(
                                                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                                    contentDescription = stringResource(if (isPaused) R.string.s_continue else R.string.pause)
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = {
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                                }
                                                showStopDialog = true
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .animateWidth(interactionSource2),
                                            colors = ButtonDefaults.filledTonalButtonColors().copy(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            ),
                                            interactionSource = interactionSource2,
                                        ) {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Stop,
                                                    contentDescription = stringResource(R.string.stop)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val smallestStep = remember(settings.weightSteps) {
                            settings.weightSteps.minOrNull()?.takeIf { it > 0.0 } ?: 2.5
                        }
                        var rotaryWeightAccum by remember { mutableFloatStateOf(0f) }
                        var weightRotaryActive by remember { mutableStateOf(false) }
                        val weightFocusRequester = remember { FocusRequester() }

                        ScreenScaffold(
                            scrollState = page1ListState,
                            edgeButton = {
                                EdgeButton(
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                        editingSetIndex = null
                                        showRepsDialog = true
                                    },
                                    buttonSize = EdgeButtonSize.Large,
                                    modifier = Modifier.scrollable(
                                        state = page1ListState,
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
                                            imageVector = MaterialSymbols.Default.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.complete_set),
                                            style = MaterialTheme.typography.displayMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        ) { paddingValues ->
                            TransformingLazyColumn(
                                state = page1ListState,
                                contentPadding = paddingValues,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                if (weightRotaryActive) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainer
                                                }
                                            )
                                            .clickable {
                                                weightRotaryActive = !weightRotaryActive
                                                if (weightRotaryActive) {
                                                    runCatching { weightFocusRequester.requestFocus() }
                                                }
                                            }
                                            .onRotaryScrollEvent { event ->
                                                if (!weightRotaryActive) return@onRotaryScrollEvent false
                                                rotaryWeightAccum += event.verticalScrollPixels
                                                val threshold = 48f
                                                var changed = false
                                                while (rotaryWeightAccum >= threshold) {
                                                    rotaryWeightAccum -= threshold
                                                    persistWeight(currentWeight + smallestStep)
                                                    changed = true
                                                }
                                                while (rotaryWeightAccum <= -threshold) {
                                                    rotaryWeightAccum += threshold
                                                    persistWeight((currentWeight - smallestStep).coerceAtLeast(0.0))
                                                    changed = true
                                                }
                                                if (changed && settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                true
                                            }
                                            .focusRequester(weightFocusRequester)
                                            .focusable()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = formatWeight(currentWeight, exercise.weightUnit),
                                            style = MaterialTheme.typography.numeralLarge,
                                            fontSize = 26.sp,
                                            lineHeight = 30.sp,
                                            color = if (weightRotaryActive) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        Text(
                                            text = if (weightRotaryActive) {
                                                stringResource(R.string.rotary_hint)
                                            } else {
                                                stringResource(R.string.weight)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            color = if (weightRotaryActive) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }

                                if (weightSuggestion != null && currentWeight + 0.01 < weightSuggestion.suggestedWeight) {
                                    item {
                                        FilledTonalButton(
                                            onClick = {
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                }
                                                persistWeight(weightSuggestion.suggestedWeight)
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                text = stringResource(
                                                    R.string.progression_suggest_pill,
                                                    formatWeightValue(weightSuggestion.suggestedWeight)
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                item {
                                    val steps = remember(settings.weightSteps) { settings.weightSteps.sorted() }

                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        steps.forEach { step ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                FilledTonalIconButton(
                                                    onClick = {
                                                        persistWeight(maxOf(0.0, currentWeight - step))
                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(
                                                                HapticFeedbackType.TextHandleMove
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = AppColors.Negative.copy(alpha = 0.16f),
                                                        contentColor = AppColors.Negative
                                                    )
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Remove,
                                                        contentDescription = "-$step",
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Text(
                                                    text = formatWeightValue(step),
                                                    style = MaterialTheme.typography.numeralMedium,
                                                    fontSize = 16.sp,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .widthIn(min = 36.dp),
                                                    textAlign = TextAlign.Center
                                                )
                                                FilledTonalIconButton(
                                                    onClick = {
                                                        persistWeight(maxOf(0.0, currentWeight + step))
                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(
                                                                HapticFeedbackType.TextHandleMove
                                                            )
                                                        }
                                                    },
                                                    modifier = Modifier.size(48.dp),
                                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                        containerColor = AppColors.Positive.copy(alpha = 0.16f),
                                                        contentColor = AppColors.Positive
                                                    )
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.Add,
                                                        contentDescription = "+$step",
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (currentSets.isNotEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.current_sets),
                                                style = MaterialTheme.typography.displaySmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            currentSets.withIndex().reversed().forEach { (index, set) ->
                                                val typePrefix = if (set.setType != SetType.WORKING) {
                                                    " (${getSetTypeStringResource(set.setType).take(1)})"
                                                } else ""
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            editingSetIndex = index
                                                            showRepsDialog = true
                                                        }
                                                        .padding(vertical = 4.dp, horizontal = 4.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "${stringResource(R.string.set)} ${set.setNumber}$typePrefix",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "${formatWeight(set.weight, exercise.weightUnit)} × ${set.reps}",
                                                        style = MaterialTheme.typography.numeralSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    val session = activeSession ?: return@FilledTonalButton
                                                    if (currentSets.isEmpty()) return@FilledTonalButton
                                                    if (settings.useHapticFeedback) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    val updatedSets = currentSets.dropLast(1)
                                                    val updatedSession = session.copy(
                                                        setsCompleted = updatedSets.size,
                                                        setsHistory = WorkoutSetJson.encode(updatedSets),
                                                        updatedAt = System.currentTimeMillis()
                                                    )
                                                    sessionViewModel.update(updatedSession)
                                                    WorkoutService.updateSession(context, updatedSession)
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(top = 2.dp),
                                                colors = ButtonDefaults.filledTonalButtonColors(
                                                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                                    contentColor = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(
                                                    text = stringResource(R.string.undo_last_set),
                                                    style = MaterialTheme.typography.displaySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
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
    }

    if (showRepsDialog) {
        val editIndex = editingSetIndex
        val editingSet = editIndex?.let { currentSets.getOrNull(it) }
        RepsInputDialog(
            initialReps = editingSet?.reps ?: currentSets.lastOrNull()?.reps ?: 10,
            initialSetType = editingSet?.setType ?: SetType.WORKING,
            title = if (editingSet != null) stringResource(R.string.edit_set) else null,
            onDismiss = {
                showRepsDialog = false
                editingSetIndex = null
            },
            onConfirm = { reps, setType ->
                val session = activeSession ?: return@RepsInputDialog
                val now = System.currentTimeMillis()
                if (editIndex != null && editingSet != null) {
                    val updatedSets = currentSets.toMutableList().apply {
                        set(
                            editIndex,
                            editingSet.copy(
                                reps = reps,
                                setType = setType,
                                weight = currentWeight
                            )
                        )
                    }
                    val updatedSession = session.copy(
                        setsCompleted = updatedSets.size,
                        setsHistory = WorkoutSetJson.encode(updatedSets),
                        currentWeight = currentWeight,
                        updatedAt = now
                    )
                    sessionViewModel.update(updatedSession)
                    WorkoutService.updateSession(context, updatedSession)
                } else {
                    val newSet = WorkoutSet(
                        setNumber = currentSets.size + 1,
                        weight = currentWeight,
                        reps = reps,
                        setType = setType
                    )
                    val prHit = WorkoutStats.detectNewPersonalRecord(
                        newSet = newSet,
                        previousCompletedSessions = previousCompletedSessions,
                        currentSessionPreviousSets = currentSets
                    )
                    if (prHit?.isAnyPr == true) {
                        lastPrHit = prHit
                    }

                    val updatedSets = currentSets + newSet
                    val shouldRest = settings.autoStartRestTimer
                    val restSecs = if (shouldRest) settings.defaultRestSeconds.coerceAtLeast(5) else 0
                    if (shouldRest) {
                        restEndsAtMillis = now + (restSecs * 1000L)
                        restRemainingSeconds = restSecs
                        RestTimerAlarmHelper.scheduleRestEndAlarm(context, restSecs)
                    }
                    val updatedSession = session.copy(
                        setsCompleted = updatedSets.size,
                        setsHistory = WorkoutSetJson.encode(updatedSets),
                        currentWeight = currentWeight,
                        isResting = shouldRest,
                        restTimerSeconds = restSecs,
                        updatedAt = now
                    )
                    sessionViewModel.update(updatedSession)
                    WorkoutService.updateSession(context, updatedSession)
                }
                showRepsDialog = false
                editingSetIndex = null
            },
            useHapticFeedback = settings.useHapticFeedback
        )
    }

    if (showStopDialog) {
        StopActiveExercise(
            onDismiss = { showStopDialog = false },
            onConfirm = {
                finishCurrentSession(advanceToNext = false)
                showStopDialog = false
            },
            setsCompleted = activeSession?.setsCompleted ?: 0,
            useHapticFeedback = settings.useHapticFeedback
        )
    }
}

private fun vibrateRestComplete(context: Context) {
    runCatching {
        val manager = context.getSystemService(VibratorManager::class.java)
        manager?.defaultVibrator?.vibrate(
            VibrationEffect.createWaveform(longArrayOf(0L, 180L, 90L, 220L), -1)
        )
    }
}
