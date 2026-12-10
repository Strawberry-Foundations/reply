package org.strawberryfoundations.reply.ui.composable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.room.entities.formatWeightValue
import kotlin.math.roundToLong

@Composable
fun rememberFormattedWeight(value: Double): String {
    val locale = LocalLocale.current.platformLocale
    return remember(value, locale) { formatWeightValue(value, locale) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeightStepper(
    currentWeight: Double,
    weightSteps: List<Double>,
    onWeightChange: (Double) -> Unit,
    useHapticFeedback: Boolean,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val haptic = LocalHapticFeedback.current
    val locale = LocalLocale.current.platformLocale
    val sortedSteps = remember(weightSteps) { weightSteps.sorted() }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sortedSteps.forEach { stepValue ->
            val stepFormatted = remember(stepValue, locale) { formatWeightValue(stepValue, locale) }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = containerColor,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        onClick = {
                            val newWeight = ((currentWeight - stepValue).coerceAtLeast(0.0) * 1000.0)
                                .roundToLong() / 1000.0
                            onWeightChange(newWeight)
                            if (useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.decrease_weight_by, stepFormatted),
                            tint = contentColor.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = stepFormatted,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )

                    IconButton(
                        onClick = {
                            val newWeight = ((currentWeight + stepValue) * 1000.0)
                                .roundToLong() / 1000.0
                            onWeightChange(newWeight)
                            if (useHapticFeedback) {
                                haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
                            }
                        },
                        modifier = Modifier.sizeIn(minWidth = 44.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.increase_weight_by, stepFormatted),
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
