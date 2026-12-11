package org.strawberryfoundations.reply.ui.views

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.Check
import org.strawberryfoundations.material.symbols.outlined.Exercise as ExerciseSymbol
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.room.entities.getExerciseGroupStringResource
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.ui.composable.ColorPickerDialog
import org.strawberryfoundations.reply.ui.composable.DeleteExerciseDialog
import org.strawberryfoundations.reply.ui.composable.EditExerciseDialog
import org.strawberryfoundations.reply.ui.composable.NoteEditDialog
import androidx.compose.ui.platform.LocalContext
import org.strawberryfoundations.reply.core.util.colorToHex
import org.strawberryfoundations.reply.core.util.darkenColor
import org.strawberryfoundations.reply.core.util.formatDuration
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.room.viewmodels.WorkoutPlanViewModel
import org.strawberryfoundations.reply.ui.composable.RoutineDialog
import org.strawberryfoundations.reply.ui.composable.WeightStepper
import org.strawberryfoundations.reply.ui.theme.customFont

private enum class ExerciseSortOption {
    RECENT,
    NAME,
    WEIGHT
}


@Composable
private fun ActiveTrainingBanner(
    exercise: Exercise,
    elapsedSeconds: Long,
    setsCompleted: Int,
    isPaused: Boolean,
    onClick: () -> Unit
) {
    val timeString = formatDuration(elapsedSeconds)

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
    val accentColor = if (isPaused) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val onAccentColor = if (isPaused) {
        MaterialTheme.colorScheme.onTertiary
    } else {
        MaterialTheme.colorScheme.onPrimary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPaused) Icons.Rounded.Pause else Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = onAccentColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = stringResource(
                            if (isPaused) R.string.training_paused else R.string.training_in_progress
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.tap_to_continue),
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.65f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = timeString,
                    style = customFont.numeralMedium,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
                Text(
                    text = stringResource(R.string.sets_completed_short, setsCompleted),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun TrainingView(
    viewModel: ExerciseViewModel = viewModel(),
    planViewModel: WorkoutPlanViewModel = viewModel(),
    settings: AppSettings,
    onExerciseClick: (Long) -> Unit,
    onActiveSessionClick: (Long) -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val exercises by viewModel.trainings.collectAsState()
    val archivedExercises by viewModel.archivedTrainings.collectAsState()
    val workoutPlans by planViewModel.plans.collectAsState()
    val exerciseGroups = remember { listOf(null) + ExerciseGroup.entries }
    var selectedGroup by remember { mutableStateOf<ExerciseGroup?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(ExerciseSortOption.RECENT) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var expandedItemIndex by remember { mutableIntStateOf(-1) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showArchived by remember { mutableStateOf(false) }
    var showRoutineDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<WorkoutPlan?>(null) }

    // Active Session State (show for both ACTIVE and PAUSED)
    val activeSession by SessionManager.currentSession.collectAsState()
    val elapsedSeconds by SessionManager.elapsedSeconds.collectAsState()
    val currentExercise = remember(activeSession, exercises) {
        activeSession?.exerciseId?.let { id -> exercises.firstOrNull { it.id == id } }
    }
    val hasOngoingSession = activeSession?.status == SessionStatus.ACTIVE ||
        activeSession?.status == SessionStatus.PAUSED

    val filteredExercises by remember(exercises, selectedGroup, searchQuery, sortOption) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val base = exercises.filter { ex ->
                val matchesGroup = selectedGroup == null || ex.group == selectedGroup
                val matchesSearch = q.isEmpty() ||
                    ex.name.lowercase().contains(q) ||
                    (ex.altName?.lowercase()?.contains(q) == true) ||
                    ex.note.lowercase().contains(q)
                matchesGroup && matchesSearch
            }
            when (sortOption) {
                ExerciseSortOption.RECENT -> base.sortedByDescending { it.updatedAt ?: it.createdAt }
                ExerciseSortOption.NAME -> base.sortedBy { it.name.lowercase() }
                ExerciseSortOption.WEIGHT -> base.sortedByDescending { it.weight ?: 0.0 }
            }
        }
    }

    var showDeleteDialog by remember { mutableStateOf(false) }
    var trainingToDelete by remember { mutableStateOf<Exercise?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val themeColorHexMap = remember(colorScheme) {
        mapOf(
            colorToHex(colorScheme.primary) to colorScheme.primary,
            colorToHex(colorScheme.secondary) to colorScheme.secondary,
            colorToHex(colorScheme.tertiary) to colorScheme.tertiary,
            colorToHex(colorScheme.error) to colorScheme.error,
            colorToHex(colorScheme.surface) to colorScheme.surface,
            colorToHex(colorScheme.background) to colorScheme.background,
            colorToHex(colorScheme.primaryContainer) to colorScheme.primaryContainer,
            colorToHex(colorScheme.secondaryContainer) to colorScheme.secondaryContainer,
            colorToHex(colorScheme.tertiaryContainer) to colorScheme.tertiaryContainer,
            colorToHex(colorScheme.outline) to colorScheme.outline,
            colorToHex(colorScheme.inversePrimary) to colorScheme.inversePrimary
        )
    }
    val defaultColorHex = remember(colorScheme.primaryContainer) {
        colorToHex(colorScheme.primaryContainer)
    }

    val listState = rememberLazyListState()
    val isFabExpanded by remember {
        derivedStateOf { listState.firstVisibleItemIndex == 0 }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            AnimatedVisibility(visible = expandedItemIndex == -1) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateDialog = true },
                    text = {
                        Text(
                            text = stringResource(R.string.add_training),
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_training)
                        )
                    },
                    expanded = isFabExpanded,
                    shape = RoundedCornerShape(24.dp)
                )
            }
        }
    ) { _ ->
        Column(modifier = Modifier.fillMaxSize()) {
            // Active / Paused Training Banner
            AnimatedVisibility(
                visible = hasOngoingSession && currentExercise != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (activeSession != null && currentExercise != null) {
                    ActiveTrainingBanner(
                        exercise = currentExercise,
                        elapsedSeconds = elapsedSeconds,
                        setsCompleted = activeSession?.setsCompleted ?: 0,
                        isPaused = activeSession?.status == SessionStatus.PAUSED,
                        onClick = { onActiveSessionClick(currentExercise.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Search & Sort bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        expandedItemIndex = -1
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_workouts),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cancel),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.weight(1f)
                )

                Box {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        onClick = { sortMenuExpanded = true },
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Sort,
                                contentDescription = stringResource(R.string.sort_by),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = sortMenuExpanded,
                        onDismissRequest = { sortMenuExpanded = false }
                    ) {
                        val sortEntries = listOf(
                            ExerciseSortOption.RECENT to R.string.sort_recent,
                            ExerciseSortOption.NAME to R.string.sort_name,
                            ExerciseSortOption.WEIGHT to R.string.sort_weight
                        )
                        sortEntries.forEach { (option, labelRes) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(labelRes),
                                        fontWeight = if (sortOption == option) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (sortOption == option) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null,
                                onClick = {
                                    sortOption = option
                                    sortMenuExpanded = false
                                    expandedItemIndex = -1
                                }
                            )
                        }
                    }
                }
            }

            // Routines horizontal section
            if (exercises.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 2.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "add_routine_chip") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            onClick = {
                                editingPlan = null
                                showRoutineDialog = true
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = stringResource(R.string.new_routine),
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = stringResource(R.string.routines),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    itemsIndexed(workoutPlans, key = { _, plan -> "plan_${plan.id}" }) { _, plan ->
                        val planItems = remember(plan.itemsJson) { plan.decodedItems() }
                        val resolvedExercises = remember(planItems, exercises) {
                            planItems.mapNotNull { item ->
                                exercises.firstOrNull {
                                    (item.exerciseSyncId.isNotBlank() && it.syncId == item.exerciseSyncId) ||
                                        it.id == item.exerciseId
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            onClick = {
                                if (resolvedExercises.isNotEmpty()) {
                                    val started = SessionManager.startRoutine(context, plan, resolvedExercises)
                                    if (started != null) {
                                        onActiveSessionClick(started.id)
                                    }
                                } else {
                                    editingPlan = plan
                                    showRoutineDialog = true
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(R.string.quick_start),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = plan.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.routine_exercises_count, resolvedExercises.size),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingPlan = plan
                                        showRoutineDialog = true
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = stringResource(R.string.edit_routine),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(exerciseGroups) { _, category ->
                    val isSelected = selectedGroup == category

                    val label = if (category == null) {
                        "${stringResource(R.string.all)} 🏋"
                    } else {
                        val emoji = getExerciseGroupEmoji(category)
                        val stringRes = getExerciseGroupStringResource(category)
                        "$stringRes $emoji"
                    }

                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.04f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "scale"
                    )

                    Button(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            selectedGroup = category
                            expandedItemIndex = -1
                        },
                        colors = if (isSelected) {
                            ButtonDefaults.buttonColors()
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        },
                        shape = if (isSelected) {
                            RoundedCornerShape(16.dp)
                        } else {
                            RoundedCornerShape(24.dp)
                        },
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .sizeIn(minWidth = 44.dp, minHeight = 40.dp),
                    ) {
                        if (isSelected) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = MaterialSymbols.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    fontSize = 14.sp,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Text(
                                text = label,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (filteredExercises.isEmpty() && archivedExercises.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = MaterialSymbols.Outlined.ExerciseSymbol,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                if (exercises.isEmpty()) R.string.no_workouts_yet else R.string.no_workouts_in_group
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.add_first_workout_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp)
                ) {
                    itemsIndexed(
                        items = filteredExercises,
                        key = { _, training -> training.id }
                    ) { index, exercise ->
                        val cardColor = remember(
                            key1 = exercise.color,
                            key2 = themeColorHexMap,
                            key3 = colorScheme.surfaceContainerHigh
                        ) {
                            themeColorHexMap[exercise.color]
                                ?: if (exercise.color.isNotBlank()) hexToColor(exercise.color)
                                else colorScheme.surfaceContainerHigh
                        }
                        val borderColor = remember(cardColor) { darkenColor(cardColor, 0.72f) }
                        val textColor = remember(cardColor) {
                            if (cardColor.luminance() > 0.5f) Color.Black else Color.White
                        }
                        val overlayColor = remember(textColor) {
                            if (textColor == Color.White) {
                                Color.Black.copy(alpha = 0.20f)
                            } else {
                                Color.White.copy(alpha = 0.32f)
                            }
                        }

                        val isExpanded = expandedItemIndex == index
                        val cardElevation by animateDpAsState(
                            targetValue = if (isExpanded) 10.dp else 4.dp,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMedium,
                                dampingRatio = Spring.DampingRatioLowBouncy
                            ),
                            label = "cardElevation"
                        )
                        val cardScale by animateFloatAsState(
                            targetValue = if (isExpanded) 1.01f else 1f,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMedium,
                                dampingRatio = Spring.DampingRatioMediumBouncy
                            ),
                            label = "cardScale"
                        )
                        val chevronRotation by animateFloatAsState(
                            targetValue = if (isExpanded) 180f else 0f,
                            label = "chevronRotation"
                        )

                        val formattedCardWeight = remember(exercise.weight, locale) {
                            formatWeightValue(exercise.weight ?: 0.0, locale)
                        }

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
                                .combinedClickable(
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                        onExerciseClick(exercise.id)
                                    },
                                    onLongClick = {
                                        expandedItemIndex = if (isExpanded) -1 else index
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                        }
                                    }
                                ),
                            colors = CardDefaults.cardColors(containerColor = cardColor),
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = cardElevation,
                                pressedElevation = cardElevation * 1.5f
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            stiffness = Spring.StiffnessMedium,
                                            dampingRatio = Spring.DampingRatioNoBouncy
                                        )
                                    )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 64.dp)
                                        .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = getExerciseGroupEmoji(exercise.group),
                                        fontSize = 18.sp,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = exercise.name,
                                            color = textColor,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontSize = 16.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!exercise.altName.isNullOrBlank()) {
                                            Text(
                                                text = exercise.altName.orEmpty(),
                                                color = textColor.copy(alpha = 0.72f),
                                                style = MaterialTheme.typography.bodySmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Spacer(Modifier.width(8.dp))

                                    Surface(
                                        color = borderColor,
                                        contentColor = textColor,
                                        shape = CircleShape,
                                        shadowElevation = 2.dp
                                    ) {
                                        Text(
                                            text = "$formattedCardWeight ${exercise.weightUnit}",
                                            style = customFont.numeralMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }

                                    Spacer(Modifier.width(4.dp))

                                    // 1-Tap Quick-Start button
                                    Surface(
                                        shape = CircleShape,
                                        color = overlayColor,
                                        onClick = {
                                            if (settings.useHapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                            }
                                            SessionManager.clearRoutine()
                                            SessionManager.startSession(
                                                context = context,
                                                exerciseId = exercise.id,
                                                weight = exercise.weight ?: 0.0
                                            )
                                            onActiveSessionClick(exercise.id)
                                        },
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = stringResource(R.string.quick_start),
                                                tint = textColor,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            expandedItemIndex = if (isExpanded) -1 else index
                                            if (settings.useHapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = stringResource(R.string.edit_exercise),
                                            tint = textColor.copy(alpha = 0.85f),
                                            modifier = Modifier.rotate(chevronRotation)
                                        )
                                    }
                                }

                                // Expanded quick-edit section
                                AnimatedVisibility(
                                    visible = isExpanded,
                                    enter = expandVertically(
                                        animationSpec = spring(
                                            stiffness = Spring.StiffnessMedium,
                                            dampingRatio = Spring.DampingRatioNoBouncy
                                        )
                                    ),
                                    exit = shrinkVertically(
                                        animationSpec = spring(
                                            stiffness = Spring.StiffnessMedium,
                                            dampingRatio = Spring.DampingRatioNoBouncy
                                        )
                                    )
                                ) {
                                    var name by remember(exercise.name) { mutableStateOf(exercise.name) }
                                    var weight by remember(exercise.weight) { mutableStateOf(exercise.weight) }
                                    var weightText by remember(exercise.weight) {
                                        mutableStateOf(
                                            exercise.weight?.let {
                                                if (it % 1.0 == 0.0) it.toInt().toString() else it.toString()
                                            } ?: ""
                                        )
                                    }
                                    var note by remember(exercise.note) { mutableStateOf(exercise.note) }
                                    var group by remember(exercise.group) { mutableStateOf(exercise.group) }
                                    var groupExpanded by remember { mutableStateOf(false) }

                                    var itemColorHex by remember(exercise.color, defaultColorHex) {
                                        mutableStateOf(exercise.color.ifBlank { defaultColorHex })
                                    }
                                    var colorDialogOpen by remember { mutableStateOf(false) }
                                    var colorPickerInitialColor by remember(itemColorHex) {
                                        mutableStateOf(hexToColor(itemColorHex))
                                    }

                                    var showNoteDialog by remember { mutableStateOf(false) }
                                    var noteInputForDialog by remember(note) { mutableStateOf(note) }

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (note.isNotBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        noteInputForDialog = note
                                                        showNoteDialog = true
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Notes,
                                                    contentDescription = stringResource(R.string.note),
                                                    tint = textColor,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = note,
                                                    color = textColor.copy(alpha = 0.88f),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(
                                                            cardColor.copy(alpha = 0.93f),
                                                            borderColor.copy(alpha = 0.92f)
                                                        )
                                                    ),
                                                )
                                                .padding(12.dp)
                                        ) {
                                            Surface(
                                                color = overlayColor,
                                                shape = RoundedCornerShape(20.dp),
                                                shadowElevation = 0.dp,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(Modifier.padding(12.dp)) {
                                                    val textFieldColors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = Color.Transparent,
                                                        unfocusedContainerColor = Color.Transparent,
                                                        focusedBorderColor = textColor.copy(alpha = 0.8f),
                                                        unfocusedBorderColor = textColor.copy(alpha = 0.45f),
                                                        cursorColor = textColor,
                                                        focusedTextColor = textColor,
                                                        unfocusedTextColor = textColor,
                                                        disabledTextColor = textColor.copy(alpha = 0.7f),
                                                        focusedLabelColor = textColor.copy(alpha = 0.8f),
                                                        unfocusedLabelColor = textColor.copy(alpha = 0.55f)
                                                    )

                                                    OutlinedTextField(
                                                        value = name,
                                                        onValueChange = { name = it },
                                                        label = {
                                                            Text(
                                                                text = stringResource(R.string.name),
                                                                style = MaterialTheme.typography.bodyMedium
                                                            )
                                                        },
                                                        singleLine = true,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = textFieldColors,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    Spacer(modifier = Modifier.height(8.dp))

                                                    Box {
                                                        OutlinedTextField(
                                                            value = "${getExerciseGroupEmoji(group)} " +
                                                                getExerciseGroupStringResource(group),
                                                            onValueChange = {},
                                                            label = {
                                                                Text(
                                                                    text = stringResource(R.string.group),
                                                                    style = MaterialTheme.typography.bodyMedium
                                                                )
                                                            },
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .clickable(
                                                                    indication = null,
                                                                    interactionSource = remember { MutableInteractionSource() }
                                                                ) { groupExpanded = !groupExpanded },
                                                            readOnly = true,
                                                            trailingIcon = {
                                                                Icon(
                                                                    imageVector = Icons.Filled.ArrowDropDown,
                                                                    contentDescription = stringResource(R.string.group),
                                                                    tint = textColor
                                                                )
                                                            },
                                                            colors = textFieldColors,
                                                            shape = RoundedCornerShape(12.dp)
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .matchParentSize()
                                                                .clickable {
                                                                    groupExpanded = !groupExpanded
                                                                }
                                                        )
                                                        DropdownMenu(
                                                            expanded = groupExpanded,
                                                            onDismissRequest = { groupExpanded = false },
                                                            modifier = Modifier
                                                                .background(color = cardColor)
                                                                .clip(RoundedCornerShape(12.dp)),
                                                            shape = RoundedCornerShape(12.dp)
                                                        ) {
                                                            val groupOptions = remember { ExerciseGroup.entries.toTypedArray() }

                                                            groupOptions.forEachIndexed { optIndex, option ->
                                                                val emoji = getExerciseGroupEmoji(option)
                                                                val groupText = getExerciseGroupStringResource(option)

                                                                DropdownMenuItem(
                                                                    text = {
                                                                        Row(
                                                                            verticalAlignment = Alignment.CenterVertically,
                                                                            modifier = Modifier.fillMaxWidth()
                                                                        ) {
                                                                            Text(
                                                                                text = emoji,
                                                                                style = MaterialTheme.typography.bodyMedium,
                                                                                modifier = Modifier.padding(end = 8.dp)
                                                                            )
                                                                            Text(
                                                                                text = groupText,
                                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                                    fontWeight = if (group == option) FontWeight.Bold else FontWeight.Normal
                                                                                ),
                                                                                color = textColor
                                                                            )
                                                                            Spacer(Modifier.weight(1f))
                                                                            if (group == option) {
                                                                                Icon(
                                                                                    Icons.Filled.Check,
                                                                                    contentDescription = null,
                                                                                    tint = textColor,
                                                                                    modifier = Modifier.size(18.dp)
                                                                                )
                                                                            }
                                                                        }
                                                                    },
                                                                    onClick = {
                                                                        group = option
                                                                        groupExpanded = false
                                                                    },
                                                                    modifier = Modifier
                                                                        .background(
                                                                            color = if (group == option) overlayColor else Color.Transparent,
                                                                            shape = RoundedCornerShape(8.dp)
                                                                        )
                                                                        .padding(horizontal = 4.dp)
                                                                )
                                                                if (optIndex < groupOptions.size - 1) {
                                                                    HorizontalDivider(
                                                                        color = textColor.copy(alpha = 0.15f),
                                                                        thickness = 0.5.dp,
                                                                        modifier = Modifier.padding(horizontal = 12.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(8.dp))

                                                    OutlinedTextField(
                                                        value = weightText,
                                                        onValueChange = { input ->
                                                            weightText = input
                                                            val normalized = input.replace(',', '.')
                                                            weight = if (normalized.isBlank()) null else normalized.toDoubleOrNull() ?: weight
                                                        },
                                                        label = {
                                                            Text(
                                                                text = stringResource(R.string.weight),
                                                                style = MaterialTheme.typography.bodyMedium
                                                            )
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        modifier = Modifier.fillMaxWidth(),
                                                        colors = textFieldColors,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )

                                                    Spacer(modifier = Modifier.height(10.dp))

                                                    WeightStepper(
                                                        currentWeight = weight ?: 0.0,
                                                        weightSteps = settings.weightSteps,
                                                        onWeightChange = { newWeight ->
                                                            weight = newWeight
                                                            weightText = if (newWeight % 1.0 == 0.0) {
                                                                newWeight.toInt().toString()
                                                            } else {
                                                                newWeight.toString()
                                                            }
                                                        },
                                                        useHapticFeedback = settings.useHapticFeedback,
                                                        containerColor = borderColor.copy(alpha = 0.65f),
                                                        contentColor = textColor,
                                                        accentColor = textColor
                                                    )
                                                }
                                            }

                                            if (colorDialogOpen) {
                                                ColorPickerDialog(
                                                    initialColor = colorPickerInitialColor,
                                                    onColorSelected = { selectedColor ->
                                                        colorPickerInitialColor = selectedColor
                                                        itemColorHex = colorToHex(selectedColor)
                                                        colorDialogOpen = false
                                                    },
                                                    onDismiss = { colorDialogOpen = false }
                                                )
                                            }
                                            if (showNoteDialog) {
                                                NoteEditDialog(
                                                    initialNote = noteInputForDialog,
                                                    onNoteSave = { updatedNote ->
                                                        note = updatedNote
                                                        noteInputForDialog = updatedNote
                                                        showNoteDialog = false
                                                    },
                                                    onDismiss = { showNoteDialog = false }
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    modifier = Modifier.size(48.dp),
                                                    shape = CircleShape,
                                                    color = overlayColor,
                                                    onClick = {
                                                        colorPickerInitialColor = hexToColor(itemColorHex)
                                                        colorDialogOpen = true
                                                    }
                                                ) {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            Icons.Filled.ColorLens,
                                                            contentDescription = stringResource(R.string.select_color),
                                                            tint = textColor,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                Surface(
                                                    modifier = Modifier.size(48.dp),
                                                    shape = CircleShape,
                                                    color = overlayColor,
                                                    onClick = {
                                                        noteInputForDialog = note
                                                        showNoteDialog = true
                                                    }
                                                ) {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Filled.EditNote,
                                                            contentDescription = stringResource(R.string.edit_note),
                                                            tint = textColor,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.weight(1f))

                                                Surface(
                                                    modifier = Modifier.size(48.dp),
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.errorContainer,
                                                    onClick = {
                                                        trainingToDelete = exercise
                                                        showDeleteDialog = true
                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.Reject)
                                                        }
                                                    }
                                                ) {
                                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            Icons.Rounded.Delete,
                                                            contentDescription = stringResource(R.string.delete_training),
                                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Button(
                                                    onClick = {
                                                        viewModel.update(
                                                            exercise.copy(
                                                                name = name.trim().ifBlank { exercise.name },
                                                                weight = weight,
                                                                note = note.trim(),
                                                                group = group,
                                                                color = itemColorHex,
                                                                updatedAt = System.currentTimeMillis()
                                                            )
                                                        )
                                                        expandedItemIndex = -1

                                                        if (settings.useHapticFeedback) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = cardColor,
                                                        contentColor = textColor
                                                    ),
                                                    shape = RoundedCornerShape(16.dp),
                                                    modifier = Modifier.heightIn(min = 48.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Filled.Save,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(ButtonDefaults.IconSize)
                                                    )
                                                    Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                                                    Text(
                                                        stringResource(R.string.save),
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredExercises.isEmpty()) {
                        item(key = "empty_active_hint") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(
                                        if (exercises.isEmpty()) R.string.no_workouts_yet else R.string.no_workouts_in_group
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    if (archivedExercises.isNotEmpty()) {
                        item(key = "archived_section_header") {
                            val arrowRotation by animateFloatAsState(
                                targetValue = if (showArchived) 180f else 0f,
                                label = "archivedArrow"
                            )
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 4.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        showArchived = !showArchived
                                    },
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Archive,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.archived_section, archivedExercises.size),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .rotate(arrowRotation)
                                    )
                                }
                            }
                        }

                        if (showArchived) {
                            itemsIndexed(
                                items = archivedExercises,
                                key = { _, archived -> "archived_${archived.id}" }
                            ) { _, archived ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = getExerciseGroupEmoji(archived.group),
                                                fontSize = 18.sp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = archived.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (archived.weight != null) {
                                                    Text(
                                                        text = "${formatWeightValue(archived.weight ?: 0.0, locale)} ${archived.weightUnit}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                                }
                                                viewModel.setArchived(archived.id, false)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Unarchive,
                                                contentDescription = stringResource(R.string.unarchive),
                                                tint = MaterialTheme.colorScheme.primary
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

        if (showCreateDialog) {
            EditExerciseDialog(
                exercise = Exercise(
                    name = "",
                    color = defaultColorHex,
                    group = selectedGroup ?: ExerciseGroup.OTHER
                ),
                onSave = { newExercise ->
                    viewModel.insert(newExercise)
                    showCreateDialog = false
                },
                onDismiss = { showCreateDialog = false },
                settings = settings,
                isNew = true
            )
        }

        if (showDeleteDialog && trainingToDelete != null) {
            DeleteExerciseDialog(
                exercise = trainingToDelete!!,
                onConfirm = {
                    viewModel.delete(trainingToDelete!!)
                    expandedItemIndex = -1
                },
                onDismiss = { showDeleteDialog = false }
            )
        }

        if (showRoutineDialog) {
            RoutineDialog(
                initialPlan = editingPlan,
                availableExercises = exercises,
                onSave = { plan ->
                    if (editingPlan == null) {
                        planViewModel.insert(plan)
                    } else {
                        planViewModel.update(plan)
                    }
                    showRoutineDialog = false
                },
                onDelete = editingPlan?.let { plan ->
                    {
                        planViewModel.delete(plan)
                        showRoutineDialog = false
                    }
                },
                onDismiss = { showRoutineDialog = false }
            )
        }
    }
}
