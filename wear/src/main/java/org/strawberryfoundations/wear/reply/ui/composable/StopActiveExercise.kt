package org.strawberryfoundations.wear.reply.ui.composable

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.AlertDialog
import androidx.wear.compose.material3.AlertDialogDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import org.strawberryfoundations.wear.reply.R

@Composable
fun StopActiveExercise(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    setsCompleted: Int = -1,
    useHapticFeedback: Boolean = true
) {
    var isVisible by remember { mutableStateOf(true) }
    val haptic = LocalHapticFeedback.current
    val transformationSpec = rememberTransformationSpec()

    AlertDialog(
        visible = isVisible,
        onDismissRequest = {
            isVisible = false
            onDismiss()
        },
        transformationSpec = transformationSpec,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.stop_training_question),
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = stringResource(
                    if (setsCompleted == 0) R.string.stop_training_cancel_confirm
                    else R.string.stop_training_confirm
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            AlertDialogDefaults.ConfirmButton(
                onClick = {
                    if (useHapticFeedback) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    isVisible = false
                    onConfirm()
                },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            )
        },
        dismissButton = {
            AlertDialogDefaults.DismissButton(
                onClick = {
                    isVisible = false
                    onDismiss()
                }
            )
        }
    )
}
