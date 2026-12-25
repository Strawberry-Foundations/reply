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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.wear.reply.MainActivity
import org.strawberryfoundations.wear.reply.R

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
                    sessionsThisWeek = 0,
                    weeklyGoal = 3,
                    dayStreak = 0
                )
            } else {
                val settings = SettingsDataStore(applicationContext).settingsFlow.first()
                val exercises = exerciseDao.getAllIncludingArchivedOnce()
                val sessions = sessionDao.getAllOnce()
                val stats = WorkoutStats.computeGlobalDashboardStats(
                    exercises = exercises,
                    sessions = sessions,
                    weeklyGoal = settings.weeklyGoalSessions
                )
                ComplicationState(
                    isActive = false,
                    activeExerciseId = null,
                    exerciseName = getString(R.string.app_name),
                    setsCompleted = 0,
                    totalSets = null,
                    sessionsThisWeek = stats.sessionsThisWeek,
                    weeklyGoal = stats.weeklyGoal,
                    dayStreak = stats.currentDayStreak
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
                sessionsThisWeek = 2,
                weeklyGoal = 3,
                dayStreak = 4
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
            "${state.sessionsThisWeek}/${state.weeklyGoal}"
        }
        val shortTitle = if (state.isActive) {
            state.exerciseName
        } else {
            getString(R.string.complication_weekly_goal)
        }
        val longText = if (state.isActive) {
            "${state.exerciseName} · ${state.setsCompleted} ${getString(R.string.sets)}"
        } else if (state.dayStreak > 0) {
            "${getString(R.string.tile_this_week, state.sessionsThisWeek, state.weeklyGoal)} · ${state.dayStreak}d"
        } else {
            getString(R.string.tile_this_week, state.sessionsThisWeek, state.weeklyGoal)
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
                    state.weeklyGoal.coerceAtLeast(1).toFloat()
                }
                val currentVal = if (state.isActive) {
                    state.setsCompleted.toFloat().coerceIn(0f, maxVal)
                } else {
                    state.sessionsThisWeek.toFloat().coerceIn(0f, maxVal)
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
        val sessionsThisWeek: Int,
        val weeklyGoal: Int,
        val dayStreak: Int
    )
}
