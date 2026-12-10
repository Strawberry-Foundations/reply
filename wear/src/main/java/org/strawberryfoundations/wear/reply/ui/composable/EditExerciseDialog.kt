package org.strawberryfoundations.wear.reply.ui.composable

import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.input.RemoteInputIntentHelper
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.formatWeight
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import org.strawberryfoundations.reply.room.entities.getExerciseGroupEmoji
import org.strawberryfoundations.reply.core.util.contrastColor
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.wear.reply.ui.theme.AppColors

private const val KEY_NAME_INPUT = "name_input"
private const val KEY_ALT_NAME_INPUT = "alt_name_input"
private const val KEY_NOTE_INPUT = "note_input"

@Composable
fun EditExerciseDialog(
    exercise: Exercise,
    onSave: (Exercise) -> Unit,
    onDismiss: () -> Unit,
    settings: AppSettings,
    isNew: Boolean = false,
) {
    var name by remember(exercise.id) { mutableStateOf(exercise.name) }
    var altName by remember(exercise.id) { mutableStateOf(exercise.altName ?: "") }
    var note by remember(exercise.id) { mutableStateOf(exercise.note) }
    var weight by remember(exercise.id) { mutableStateOf(exercise.weight) }
    var weightUnit by remember(exercise.id) { mutableStateOf(exercise.weightUnit.ifBlank { "kg" }) }
    var selectedGroup by remember(exercise.id) { mutableStateOf(exercise.group) }
    var selectedColor by remember(exercise.id) {
        mutableStateOf(
            exercise.color.ifBlank { AppColors.DefaultExercisePresets.first() }
        )
    }

    val haptic = LocalHapticFeedback.current

    val nameInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val results: Bundle = RemoteInput.getResultsFromIntent(data)
            val newName = results.getCharSequence(KEY_NAME_INPUT)
            if (newName != null) {
                name = newName.toString()
            }
        }
    }

    val altNameInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val results: Bundle = RemoteInput.getResultsFromIntent(data)
            val newAltName = results.getCharSequence(KEY_ALT_NAME_INPUT)
            if (newAltName != null) {
                altName = newAltName.toString()
            }
        }
    }

    val noteInputLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.let { data ->
            val results: Bundle = RemoteInput.getResultsFromIntent(data)
            val newNote = results.getCharSequence(KEY_NOTE_INPUT)
            if (newNote != null) {
                note = newNote.toString()
            }
        }
    }

    Dialog(
        visible = true,
        onDismissRequest = onDismiss,
    ) {
        val listState = rememberTransformingLazyColumnState()
        val transformationSpec = rememberTransformationSpec()
        val canSave = name.isNotBlank()

        ScreenScaffold(
            scrollState = listState,
            edgeButton = {
                EdgeButton(
                    enabled = canSave,
                    onClick = {
                        if (!canSave) return@EdgeButton
                        if (settings.useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        onSave(
                            exercise.copy(
                                name = name.trim(),
                                altName = altName.trim().ifBlank { null },
                                note = note.trim(),
                                weight = weight,
                                weightUnit = weightUnit,
                                group = selectedGroup,
                                color = selectedColor,
                                updatedAt = if (isNew) null else System.currentTimeMillis()
                            )
                        )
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
                            imageVector = if (isNew) Icons.Rounded.Add else Icons.Rounded.Save,
                            contentDescription = stringResource(if (isNew) R.string.add else R.string.save)
                        )
                        Text(
                            text = stringResource(if (isNew) R.string.add else R.string.save),
                            style = MaterialTheme.typography.displayMedium,
                        )
                    }
                }
            }
        ) { paddingValues ->
            TransformingLazyColumn(
                state = listState,
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isNew) Icons.Rounded.Add else Icons.Rounded.Edit,
                                contentDescription = stringResource(
                                    if (isNew) R.string.add_training else R.string.edit
                                ),
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    if (isNew) R.string.add_training else R.string.edit
                                ),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Name (required)
                item {
                    val label = stringResource(R.string.name)
                    Button(
                        onClick = {
                            val intent: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                            val remoteInputs: List<RemoteInput> = listOf(
                                RemoteInput.Builder(KEY_NAME_INPUT)
                                    .setLabel(label)
                                    .setChoices(if (name.isNotBlank()) arrayOf(name) else emptyArray())
                                    .build()
                            )
                            RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)
                            nameInputLauncher.launch(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = if (name.isBlank()) {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors()
                        },
                        secondaryLabel = {
                            Text(
                                text = name.ifBlank { "-" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Weight display
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.weight),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = formatWeight(
                                weight = weight ?: 0.0,
                                unit = weightUnit,
                                fallback = "0 $weightUnit"
                            ),
                            style = MaterialTheme.typography.numeralLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("kg", "lbs").forEach { unitOption ->
                                val selected = weightUnit.equals(unitOption, ignoreCase = true)
                                FilledTonalButton(
                                    onClick = {
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                        weightUnit = unitOption
                                    },
                                    modifier = Modifier.height(34.dp),
                                    colors = if (selected) {
                                        ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    } else {
                                        ButtonDefaults.filledTonalButtonColors()
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = unitOption,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Weight steps with >= 44dp touch targets
                item {
                    val steps = remember(settings.weightSteps) { settings.weightSteps.sorted() }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        steps.chunked(2).forEach { rowSteps ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                rowSteps.forEach { step ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        FilledTonalIconButton(
                                            onClick = {
                                                weight = ((weight ?: 0.0) - step).coerceAtLeast(0.0)
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = AppColors.Negative.copy(alpha = 0.16f),
                                                contentColor = AppColors.Negative
                                            )
                                        ) {
                                            Icon(
                                                Icons.Filled.Remove,
                                                contentDescription = "-$step",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            text = formatWeightValue(step),
                                            style = MaterialTheme.typography.numeralSmall,
                                            modifier = Modifier.widthIn(min = 30.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        FilledTonalIconButton(
                                            onClick = {
                                                weight = (weight ?: 0.0) + step
                                                if (settings.useHapticFeedback) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
                                            modifier = Modifier.size(40.dp),
                                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                                containerColor = AppColors.Positive.copy(alpha = 0.16f),
                                                contentColor = AppColors.Positive
                                            )
                                        ) {
                                            Icon(
                                                Icons.Rounded.Add,
                                                contentDescription = "+$step",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Group
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.group),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExerciseGroup.entries.forEach { group ->
                                val isSelected = selectedGroup == group
                                val scale by animateFloatAsState(
                                    targetValue = if (isSelected) 1.06f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "groupScale"
                                )

                                Button(
                                    onClick = {
                                        selectedGroup = group
                                        if (settings.useHapticFeedback) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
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
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = getExerciseGroupEmoji(group),
                                            fontSize = 18.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Color picker
                item {
                    val palette = remember(exercise.color) {
                        val base = AppColors.DefaultExercisePresets
                        if (exercise.color.isNotBlank() && exercise.color !in base) {
                            listOf(exercise.color) + base
                        } else {
                            base
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.color),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            palette.forEach { hex ->
                                val swatchColor = hexToColor(hex)
                                val isSelected = selectedColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(
                                                    BorderStroke(2.dp, MaterialTheme.colorScheme.onSurface),
                                                    CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clickable {
                                            selectedColor = hex
                                            if (settings.useHapticFeedback) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = contrastColor(swatchColor),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Alt Name
                item {
                    val label = stringResource(R.string.alt_name)
                    Button(
                        onClick = {
                            val intent: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                            val remoteInputs: List<RemoteInput> = listOf(
                                RemoteInput.Builder(KEY_ALT_NAME_INPUT)
                                    .setLabel(label)
                                    .setChoices(if (altName.isNotBlank()) arrayOf(altName) else emptyArray())
                                    .build()
                            )
                            RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)
                            altNameInputLauncher.launch(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        secondaryLabel = {
                            Text(
                                text = altName.ifBlank { "-" },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Note
                item {
                    val label = stringResource(R.string.note)
                    Button(
                        onClick = {
                            val intent: Intent = RemoteInputIntentHelper.createActionRemoteInputIntent()
                            val remoteInputs: List<RemoteInput> = listOf(
                                RemoteInput.Builder(KEY_NOTE_INPUT)
                                    .setLabel(label)
                                    .setChoices(if (note.isNotBlank()) arrayOf(note) else emptyArray())
                                    .build()
                            )
                            RemoteInputIntentHelper.putRemoteInputsExtra(intent, remoteInputs)
                            noteInputLauncher.launch(intent)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        secondaryLabel = {
                            Text(
                                text = note.ifBlank { "-" },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Cancel button
                item {
                    CompactButton(
                        onClick = {
                            if (settings.useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            onDismiss()
                        },
                        modifier = Modifier
                            .transformedHeight(this, transformationSpec),
                        transformation = SurfaceTransformation(transformationSpec),
                        colors = ButtonDefaults.filledTonalButtonColors(),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cancel)
                            )
                        }
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            }
        }
    }
}
