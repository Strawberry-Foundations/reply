package org.strawberryfoundations.wear.reply.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.strawberryfoundations.wear.reply.MainActivity
import org.strawberryfoundations.wear.reply.R
import org.strawberryfoundations.reply.room.AppDatabase

class ReplyComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val state = withContext(Dispatchers.IO) {
            val db = AppDatabase.getInstance(applicationContext)
            val sessionDao = db.workoutSessionDao()
            val exerciseDao = db.trainingDao()

            val activeSession = sessionDao.getActiveSessionOnce()
            if (activeSession != null) {
                val exercise = exerciseDao.getById(activeSession.exerciseId)
                ComplicationState(
                    isActive = true,
                    activeExerciseId = activeSession.exerciseId,
                    exerciseName = exercise?.name ?: getString(R.string.workout),
                    setsCompleted = activeSession.setsCompleted,
                    totalSets = activeSession.totalSets,
                    completedSessions = 0,
                    exerciseCount = 0
                )
            } else {
                ComplicationState(
                    isActive = false,
                    activeExerciseId = null,
                    exerciseName = getString(R.string.app_name),
                    setsCompleted = 0,
                    totalSets = null,
                    completedSessions = sessionDao.countCompletedSessions(),
                    exerciseCount = exerciseDao.countActiveExercises()
                )
            }
        }

        return buildComplicationData(request.complicationType, state)
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? {
        return buildComplicationData(
            type = type,
            state = ComplicationState(
                isActive = false,
                activeExerciseId = null,
                exerciseName = getString(R.string.app_name),
                setsCompleted = 0,
                totalSets = null,
                completedSessions = 12,
                exerciseCount = 6
            )
        )
    }

    private fun buildComplicationData(
        type: ComplicationType,
        state: ComplicationState
    ): ComplicationData? {
        val tapIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (state.isActive && state.activeExerciseId != null && state.activeExerciseId > 0L) {
                putExtra(MainActivity.EXTRA_EXERCISE_ID, state.activeExerciseId)
            }
        }
        val tapPendingIntent = PendingIntent.getActivity(
            this,
            state.activeExerciseId?.toInt() ?: 0,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val monoImage = MonochromaticImage.Builder(
            Icon.createWithResource(this, R.drawable.ic_tile_workout)
        ).build()

        val shortText = if (state.isActive) {
            "${state.setsCompleted} ${getString(R.string.sets)}"
        } else {
            state.completedSessions.toString()
        }
        val shortTitle = if (state.isActive) {
            state.exerciseName
        } else {
            getString(R.string.sessions)
        }
        val longText = if (state.isActive) {
            "${state.exerciseName} · ${state.setsCompleted} ${getString(R.string.sets)}"
        } else {
            "${state.completedSessions} ${getString(R.string.sessions)} · ${state.exerciseCount} ${getString(R.string.workouts)}"
        }
        val contentDesc = PlainComplicationText.Builder(longText).build()

        return when (type) {
            ComplicationType.SHORT_TEXT -> {
                ShortTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(shortText).build(),
                    contentDescription = contentDesc
                )
                    .setTitle(PlainComplicationText.Builder(shortTitle).build())
                    .setMonochromaticImage(monoImage)
                    .setTapAction(tapPendingIntent)
                    .build()
            }

            ComplicationType.LONG_TEXT -> {
                LongTextComplicationData.Builder(
                    text = PlainComplicationText.Builder(longText).build(),
                    contentDescription = contentDesc
                )
                    .setTitle(
                        PlainComplicationText.Builder(
                            if (state.isActive) getString(R.string.active_workout)
                            else getString(R.string.app_name)
                        ).build()
                    )
                    .setMonochromaticImage(monoImage)
                    .setTapAction(tapPendingIntent)
                    .build()
            }

            ComplicationType.RANGED_VALUE -> {
                val maxVal = if (state.isActive) {
                    (state.totalSets?.takeIf { it > 0 } ?: maxOf(state.setsCompleted, 4)).toFloat()
                } else {
                    maxOf(state.completedSessions, 10).toFloat()
                }
                val currentVal = if (state.isActive) {
                    state.setsCompleted.toFloat().coerceIn(0f, maxVal)
                } else {
                    state.completedSessions.toFloat().coerceIn(0f, maxVal)
                }
                RangedValueComplicationData.Builder(
                    value = currentVal,
                    min = 0f,
                    max = maxVal,
                    contentDescription = contentDesc
                )
                    .setText(PlainComplicationText.Builder(shortText).build())
                    .setTitle(PlainComplicationText.Builder(shortTitle).build())
                    .setMonochromaticImage(monoImage)
                    .setTapAction(tapPendingIntent)
                    .build()
            }

            ComplicationType.MONOCHROMATIC_IMAGE -> {
                MonochromaticImageComplicationData.Builder(
                    monochromaticImage = monoImage,
                    contentDescription = contentDesc
                )
                    .setTapAction(tapPendingIntent)
                    .build()
            }

            else -> null
        }
    }

    private data class ComplicationState(
        val isActive: Boolean,
        val activeExerciseId: Long?,
        val exerciseName: String,
        val setsCompleted: Int,
        val totalSets: Int?,
        val completedSessions: Int,
        val exerciseCount: Int
    )
}
