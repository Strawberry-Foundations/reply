package org.strawberryfoundations.wear.reply.ui.views

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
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
import kotlinx.coroutines.delay
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.Exercise
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.util.Cookie9Shape
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.formatWeight
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.entities.getExerciseGroupStringResource
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutPlanViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.wear.reply.ui.composable.EditExerciseDialog
import org.strawberryfoundations.reply.core.util.contrastColor
import org.strawberryfoundations.reply.core.util.darkenColor
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.wear.reply.ui.theme.AppColors

@Composable
fun TrainingView(
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
    planViewModel: WorkoutPlanViewModel = viewModel(),
    settings: AppSettings,
    onExerciseClick: (Long) -> Unit,
    onActiveWorkoutClick: (Long) -> Unit = {},
    onStartRoutine: (WorkoutPlan) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val exercises by viewModel.trainings.collectAsState()
    val archivedExercises by viewModel.archivedTrainings.collectAsState()
    val activeSession by sessionViewModel.activeSession.collectAsState()
    val plans by planViewModel.plans.collectAsState()
    val exercisesUi by viewModel.trainingsUi.collectAsState(initial = emptyList())
    val uiById = remember(exercisesUi) { exercisesUi.associateBy { it.exercise.id } }

    var showArchived by remember { mutableStateOf(false) }

    val addTrainingText = stringResource(R.string.add_training)
    val noteText = stringResource(R.string.note)
    val noNoteText = stringResource(R.string.no_note)
    val allText = stringResource(R.string.all)
    val exerciseGroups = remember { listOf(null) + ExerciseGroup.entries }
    var selectedGroupIndex by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredExercises by remember(exercises, selectedGroupIndex) {
        derivedStateOf {
            val selectedGroup = exerciseGroups[selectedGroupIndex]
            if (selectedGroup == null) {
                exercises.toList()
            } else {
                exercises.filter { it.group == selectedGroup }
            }
        }
    }

    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    var expandedExerciseId by remember { mutableStateOf<Long?>(null) }
    var bobExerciseId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(bobExerciseId) {
        if (bobExerciseId != null) {
            delay(160)
            bobExerciseId = null
        }
    }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(
                onClick = {
                    if (settings.useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    showCreateDialog = true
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
                        imageVector = Icons.Rounded.Add,
                        contentDescription = addTrainingText,
                    )
                    Text(
                        text = addTrainingText,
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
                            imageVector = MaterialSymbols.Filled.Exercise,
                            contentDescription = stringResource(R.string.workout),
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.workout),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Active or paused workout banner
            val currentSession = activeSession
            if (currentSession != null && (currentSession.status == SessionStatus.ACTIVE || currentSession.status == SessionStatus.PAUSED)) {
                item(key = "active_workout_banner") {
                    val activeExercise = exercises.firstOrNull { it.id == currentSession.exerciseId }
                    val isPaused = currentSession.status == SessionStatus.PAUSED
                    val containerColor = if (isPaused) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                    val contentColor = if (isPaused) {
                        MaterialTheme.colorScheme.onTertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }

                    Button(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onActiveWorkoutClick(currentSession.exerciseId)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = containerColor
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (isPaused) R.string.training_paused else R.string.active_workout
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor
                                )
                                Text(
                                    text = activeExercise?.name ?: "...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            val infiniteTransition = rememberInfiniteTransition(label = "infinite rotation")
                            val rotation by infiniteTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 360f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(3000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "rotation"
                            )

                            Box(
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { rotationZ = if (isPaused) 0f else rotation }
                                        .background(
                                            color = contentColor,
                                            shape = Cookie9Shape
                                        )
                                )
                                Icon(
                                    imageVector = if (isPaused) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = containerColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Routines section (synced from phone)
            if (plans.isNotEmpty()) {
                item(key = "routines_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.routines),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                items(
                    count = plans.size,
                    key = { "plan_${plans[it].id}" }
                ) { index ->
                    val plan = plans[index]
                    val validCount = plan.decodedItems().count { item ->
                        exercises.any { ex ->
                            (item.exerciseSyncId.isNotBlank() && ex.syncId == item.exerciseSyncId) ||
                                (item.exerciseId > 0L && ex.id == item.exerciseId)
                        }
                    }
                    Button(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            }
                            onStartRoutine(plan)
                        },
                        enabled = validCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            ) {
                                Text(
                                    text = plan.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.routine_exercises_count, validCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Category label + filter buttons (stable fixed size, no width jumps)
            if (exercises.isNotEmpty()) {
                item(key = "category_filter") {
                    val selectedGroup = exerciseGroups[selectedGroupIndex]
                    val categoryText = if (selectedGroup == null) {
                        "🏋 $allText"
                    } else {
                        "${getExerciseGroupEmoji(selectedGroup)} ${getExerciseGroupStringResource(selectedGroup)}"
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = categoryText,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(0.85f),
                            maxItemsInEachRow = 3,
                            horizontalArrangement = Arrangement.spacedBy(
                                space = 6.dp,
                                alignment = Alignment.CenterHorizontally
                            ),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            exerciseGroups.forEachIndexed { index, group ->
                                val isSelected = selectedGroupIndex == index
                                val emoji = if (group == null) "🏋" else getExerciseGroupEmoji(group)

                                val scale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.06f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "categoryScale"
                                )

                                Button(
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        selectedGroupIndex = index
                                    },
                                    colors = if (isSelected) {
                                        ButtonDefaults.buttonColors()
                                    } else {
                                        ButtonDefaults.filledTonalButtonColors()
                                    },
                                    shape = if (isSelected) {
                                        Cookie9Shape
                                    } else {
                                        CircleShape
                                    },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        },
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 16.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Empty states
            if (exercises.isEmpty()) {
                item(key = "empty_workouts") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = Cookie9Shape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MaterialSymbols.Filled.Exercise,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.empty_workouts_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.empty_workouts_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (filteredExercises.isEmpty()) {
                item(key = "empty_filtered") {
                    Text(
                        text = stringResource(R.string.empty_filtered_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }

            // Exercise list
            items(
                count = filteredExercises.size,
                key = { filteredExercises[it].id }
            ) { index ->
                val exercise = filteredExercises[index]
                val isExpanded = expandedExerciseId == exercise.id
                val ui = uiById[exercise.id]

                val buttonColor = ui?.buttonColor ?: remember(exercise.id, exercise.color) { hexToColor(exercise.color) }
                val fgColor = ui?.fgColor ?: remember(exercise.id, buttonColor) { contrastColor(buttonColor) }
                val secondaryBgColor = ui?.secondaryBgColor ?: remember(exercise.id, buttonColor) { darkenColor(buttonColor) }
                val secondaryTextColor = ui?.secondaryTextColor ?: remember(exercise.id, secondaryBgColor) { contrastColor(secondaryBgColor) }

                val scale by animateFloatAsState(
                    targetValue = if (bobExerciseId == exercise.id) 1.02f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "exerciseScale"
                )

                Button(
                    modifier = Modifier
                        .fillMaxWidth()
                        .transformedHeight(this, transformationSpec)
                        .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .animateContentSize()
                        .heightIn(min = 48.dp),
                    transformation = SurfaceTransformation(transformationSpec),
                    onClick = {
                        onExerciseClick(exercise.id)
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                    },
                    onLongClick = {
                        val willExpand = !isExpanded
                        expandedExerciseId = if (isExpanded) null else exercise.id
                        if (willExpand) bobExerciseId = exercise.id
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = buttonColor
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = exercise.name,
                                color = fgColor,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 6.dp),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = if (isExpanded) 2 else 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (exercise.weight != null) {
                                    Box(
                                        modifier = Modifier
                                            .background(color = secondaryBgColor, shape = CircleShape)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = formatWeight(exercise.weight, exercise.weightUnit),
                                            color = secondaryTextColor,
                                            style = MaterialTheme.typography.numeralMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isExpanded) {
                                        Icons.Rounded.KeyboardArrowUp
                                    } else {
                                        Icons.Rounded.KeyboardArrowDown
                                    },
                                    contentDescription = null,
                                    tint = fgColor.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Expanded card
                        AnimatedVisibility(
                            visible = isExpanded,
                            enter = expandVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            ) + fadeIn(),
                            exit = shrinkVertically(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            ) + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        start = 2.dp,
                                        end = 4.dp,
                                        top = 8.dp,
                                        bottom = 4.dp
                                    ),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (selectedGroupIndex == 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = getExerciseGroupEmoji(exercise.group),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fgColor
                                        )
                                        Text(
                                            text = getExerciseGroupStringResource(exercise.group),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = fgColor,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Notes,
                                        contentDescription = noteText,
                                        tint = fgColor,
                                        modifier = Modifier.size(16.dp)
                                    )

                                    Text(
                                        text = exercise.note.ifBlank { noNoteText },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = fgColor,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Archived Exercises Section
            if (archivedExercises.isNotEmpty()) {
                item(key = "archived_header") {
                    Button(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            showArchived = !showArchived
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Archive,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.archived_section, archivedExercises.size),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (showArchived) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (showArchived) {
                    items(
                        count = archivedExercises.size,
                        key = { "archived_${archivedExercises[it].id}" }
                    ) { index ->
                        val archived = archivedExercises[index]
                        Button(
                            onClick = {
                                if (settings.useHapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                }
                                viewModel.setArchived(archived.id, false)
                                AutoSyncManager.scheduleSync(context)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .transformedHeight(this, transformationSpec)
                                .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                            transformation = SurfaceTransformation(transformationSpec),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = archived.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (archived.weight != null) {
                                        Text(
                                            text = formatWeight(archived.weight, archived.weightUnit),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Unarchive,
                                    contentDescription = stringResource(R.string.unarchive),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        val defaultGroup = exerciseGroups[selectedGroupIndex] ?: ExerciseGroup.OTHER
        val nextColor = remember(exercises.size) {
            AppColors.DefaultExercisePresets[exercises.size % AppColors.DefaultExercisePresets.size]
        }
        EditExerciseDialog(
            exercise = Exercise(
                name = "",
                weight = null,
                group = defaultGroup,
                color = nextColor
            ),
            onSave = { newExercise ->
                viewModel.insert(newExercise)
                AutoSyncManager.scheduleSync(context)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false },
            settings = settings,
            isNew = true
        )
    }
}
