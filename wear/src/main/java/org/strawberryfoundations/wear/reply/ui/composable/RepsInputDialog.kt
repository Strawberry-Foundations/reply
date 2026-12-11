package org.strawberryfoundations.wear.reply.ui.composable

import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.Dialog
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.default.Check
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.getSetTypeStringResource
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.wear.reply.ui.theme.AppColors

@Composable
fun RepsInputDialog(
    initialReps: Int = 10,
    initialSetType: SetType = SetType.WORKING,
    title: String? = null,
    onDismiss: () -> Unit,
    onConfirm: (Int, SetType) -> Unit,
    useHapticFeedback: Boolean = true
) {
    var reps by remember(initialReps) { mutableIntStateOf(initialReps.coerceAtLeast(1)) }
    var setType by remember(initialSetType) { mutableStateOf(initialSetType) }
    var isVisible by remember { mutableStateOf(true) }
    var rotaryAccumulator by remember { mutableFloatStateOf(0f) }
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val listState = rememberTransformingLazyColumnState()
    val transformationSpec = rememberTransformationSpec()

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    Dialog(
        visible = isVisible,
        onDismissRequest = {
            isVisible = false
            onDismiss()
        }
    ) {
        ScreenScaffold(
            scrollState = listState,
            modifier = Modifier
                .onRotaryScrollEvent { event ->
                    rotaryAccumulator += event.verticalScrollPixels
                    val threshold = 48f
                    var changed = false
                    while (rotaryAccumulator >= threshold) {
                        rotaryAccumulator -= threshold
                        reps = (reps + 1).coerceAtMost(999)
                        changed = true
                    }
                    while (rotaryAccumulator <= -threshold) {
                        rotaryAccumulator += threshold
                        if (reps > 1) {
                            reps -= 1
                            changed = true
                        }
                    }
                    if (changed && useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    true
                }
                .focusRequester(focusRequester)
                .focusable(),
            edgeButton = {
                EdgeButton(
                    onClick = {
                        if (useHapticFeedback) {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        }
                        isVisible = false
                        onConfirm(reps, setType)
                    },
                    buttonSize = EdgeButtonSize.Medium,
                    modifier = Modifier.scrollable(
                        state = listState,
                        orientation = Orientation.Vertical,
                        reverseDirection = true,
                        overscrollEffect = rememberOverscrollEffect()
                    )
                ) {
                    Icon(
                        imageVector = MaterialSymbols.Default.Check,
                        contentDescription = stringResource(R.string.confirm)
                    )
                }
            }
        ) { paddingValues ->
            TransformingLazyColumn(
                state = listState,
                contentPadding = paddingValues,
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    ListHeader(
                        modifier = Modifier
                            .fillMaxWidth()
                            .transformedHeight(this, transformationSpec)
                            .minimumVerticalContentPadding(ListHeaderDefaults.minimumTopListContentPadding),
                        transformation = SurfaceTransformation(transformationSpec)
                    ) {
                        Text(
                            text = title ?: stringResource(R.string.enter_reps),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Reps picker
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (reps > 1) {
                                    reps--
                                    if (useHapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            },
                            enabled = reps > 1,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = "-",
                                tint = if (reps > 1) {
                                    AppColors.Negative
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Text(
                            text = reps.toString(),
                            style = MaterialTheme.typography.numeralExtraLarge,
                            modifier = Modifier.widthIn(min = 52.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.primary
                        )

                        FilledTonalIconButton(
                            onClick = {
                                reps++
                                if (useHapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "+",
                                tint = AppColors.Positive,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Rotary hint
                item {
                    Text(
                        text = stringResource(R.string.rotary_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // Set type cycle chip
                item {
                    FilledTonalButton(
                        onClick = {
                            if (useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            val types = SetType.entries
                            setType = types[(types.indexOf(setType) + 1) % types.size]
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = "${stringResource(R.string.set_type)}: ${getSetTypeStringResource(setType)}",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Quick select buttons (2x2 grid for >= 44dp touch targets)
                item {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        maxItemsInEachRow = 2
                    ) {
                        listOf(8, 10, 12, 15).forEach { quickRep ->
                            val selected = reps == quickRep
                            FilledTonalButton(
                                onClick = {
                                    reps = quickRep
                                    if (useHapticFeedback) {
                                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                                    }
                                },
                                modifier = Modifier
                                    .width(56.dp)
                                    .height(44.dp),
                                colors = if (selected) {
                                    ButtonDefaults.buttonColors()
                                } else {
                                    ButtonDefaults.filledTonalButtonColors()
                                }
                            ) {
                                Text(
                                    text = quickRep.toString(),
                                    style = MaterialTheme.typography.numeralMedium,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
