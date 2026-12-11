package org.strawberryfoundations.reply.ui.composable

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.room.entities.ExerciseType
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.getSetTypeStringResource
import org.strawberryfoundations.reply.ui.theme.customFont

data class SetInputResult(
    val weight: Double,
    val reps: Int,
    val setType: SetType = SetType.WORKING,
    val rpe: Int? = null,
    val durationSeconds: Int? = null,
    val distanceMeters: Double? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepsInputDialog(
    onDismiss: () -> Unit,
    onConfirm: (SetInputResult) -> Unit,
    initialReps: Int = 10,
    initialWeight: Double = 0.0,
    initialSetType: SetType = SetType.WORKING,
    initialRpe: Int? = null,
    initialDurationSeconds: Int? = null,
    initialDistanceMeters: Double? = null,
    exerciseType: ExerciseType = ExerciseType.WEIGHT_REPS,
    isEdit: Boolean = false,
    useHapticFeedback: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var reps by remember(initialReps) { mutableIntStateOf(initialReps.coerceAtLeast(1)) }
    var weightText by remember(initialWeight) {
        mutableStateOf(
            if (initialWeight % 1.0 == 0.0) initialWeight.toInt().toString() else initialWeight.toString()
        )
    }
    var setType by remember(initialSetType) { mutableStateOf(initialSetType) }
    var rpe by remember(initialRpe) { mutableStateOf(initialRpe) }
    var durationText by remember(initialDurationSeconds) {
        mutableStateOf(initialDurationSeconds?.toString().orEmpty())
    }
    var distanceText by remember(initialDistanceMeters) {
        mutableStateOf(initialDistanceMeters?.let { if (it % 1.0 == 0.0) it.toInt().toString() else it.toString() }.orEmpty())
    }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { isVisible = true }

    val springSpec = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    val scale by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.85f,
        animationSpec = springSpec,
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(200),
        label = "alpha",
        finishedListener = { if (!isVisible) onDismiss() }
    )

    val closeWithAnimation = { isVisible = false }

    Dialog(
        onDismissRequest = closeWithAnimation,
        properties = DialogProperties(usePlatformDefaultWidth = true)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                },
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = stringResource(if (isEdit) R.string.edit_set else R.string.enter_reps),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.how_many_reps),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isEdit && exerciseType == ExerciseType.WEIGHT_REPS) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it },
                        label = { Text(stringResource(R.string.weight_kg)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Reps stepper
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            if (reps > 1) {
                                reps--
                                if (useHapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                }
                            }
                        },
                        enabled = reps > 1,
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Remove, contentDescription = null)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Text(
                        text = reps.toString(),
                        style = customFont.numeralMedium,
                        fontSize = 44.sp,
                        modifier = Modifier.widthIn(min = 80.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.width(16.dp))

                    FilledTonalIconButton(
                        onClick = {
                            reps++
                            if (useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            }
                        },
                        modifier = Modifier.size(50.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(6, 8, 10, 12, 15).forEach { quickRep ->
                        FilterChip(
                            selected = reps == quickRep,
                            onClick = {
                                reps = quickRep
                                if (useHapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                                }
                            },
                            label = {
                                Text(
                                    text = quickRep.toString(),
                                    fontWeight = if (reps == quickRep) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        )
                    }
                }

                // Duration / Distance inputs for TIME_BASED & CARDIO
                if (exerciseType == ExerciseType.TIME_BASED || exerciseType == ExerciseType.CARDIO) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it.filter { ch -> ch.isDigit() } },
                            label = { Text(stringResource(R.string.duration_seconds_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        if (exerciseType == ExerciseType.CARDIO) {
                            OutlinedTextField(
                                value = distanceText,
                                onValueChange = { distanceText = it },
                                label = { Text(stringResource(R.string.distance_meters_label)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Set Type selector
                Text(
                    text = stringResource(R.string.set_type),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SetType.entries.forEach { type ->
                        FilterChip(
                            selected = setType == type,
                            onClick = { setType = type },
                            label = { Text(getSetTypeStringResource(type)) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Optional RPE selector (6–10)
                Text(
                    text = stringResource(R.string.rpe_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = rpe == null,
                        onClick = { rpe = null },
                        label = { Text(stringResource(R.string.rpe_none)) }
                    )
                    listOf(6, 7, 8, 9, 10).forEach { value ->
                        FilterChip(
                            selected = rpe == value,
                            onClick = { rpe = value },
                            label = { Text("$value") }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = closeWithAnimation) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedWeight = weightText.replace(',', '.').toDoubleOrNull() ?: initialWeight
                            val parsedDuration = durationText.toIntOrNull()
                            val parsedDistance = distanceText.replace(',', '.').toDoubleOrNull()
                            onConfirm(
                                SetInputResult(
                                    weight = parsedWeight.coerceAtLeast(0.0),
                                    reps = reps,
                                    setType = setType,
                                    rpe = rpe,
                                    durationSeconds = parsedDuration,
                                    distanceMeters = parsedDistance
                                )
                            )
                            closeWithAnimation()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.confirm),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
