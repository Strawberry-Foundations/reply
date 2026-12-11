package org.strawberryfoundations.reply.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.strawberryfoundations.reply.MainActivity
import org.strawberryfoundations.reply.R
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.service.WorkoutService

private data class WidgetSnapshot(
    val sessionsThisWeek: Int,
    val weeklyGoal: Int,
    val dayStreak: Int,
    val recentExercises: List<Exercise>
)

class ReplyGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, MEDIUM_SIZE, LARGE_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = withContext(Dispatchers.IO) {
            runCatching { loadSnapshot(context) }.getOrElse {
                WidgetSnapshot(
                    sessionsThisWeek = 0,
                    weeklyGoal = 4,
                    dayStreak = 0,
                    recentExercises = emptyList()
                )
            }
        }

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, snapshot = snapshot)
            }
        }
    }

    private suspend fun loadSnapshot(context: Context): WidgetSnapshot {
        val db = AppDatabase.getInstance(context)
        val settings = SettingsDataStore(context).settingsFlow.first()
        val exercises = db.trainingDao().getAllIncludingArchivedOnce()
        val sessions = db.workoutSessionDao().getAllOnce()
        val stats = WorkoutStats.computeGlobalDashboardStats(
            exercises = exercises,
            sessions = sessions,
            weeklyGoal = settings.weeklyGoalSessions
        )
        val recent = db.trainingDao().getRecentExercisesOnce(limit = 3)
        return WidgetSnapshot(
            sessionsThisWeek = stats.sessionsThisWeek,
            weeklyGoal = stats.weeklyGoal,
            dayStreak = stats.currentDayStreak,
            recentExercises = recent
        )
    }

    companion object {
        private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
        private val MEDIUM_SIZE = DpSize(240.dp, 110.dp)
        private val LARGE_SIZE = DpSize(260.dp, 200.dp)

        suspend fun refresh(context: Context) {
            ReplyGlanceWidget().updateAll(context.applicationContext)
        }
    }
}

@Composable
private fun WidgetContent(
    context: Context,
    snapshot: WidgetSnapshot
) {
    val size = LocalSize.current
    val showQuickList = size.height >= 160.dp && snapshot.recentExercises.isNotEmpty()
    val showStreakPill = size.width >= 210.dp

    val openAppIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(14.dp)
            .clickable(actionStartActivity(openAppIntent))
    ) {
        // Header row
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = context.getString(R.string.widget_title),
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "${snapshot.sessionsThisWeek} / ${snapshot.weeklyGoal}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurface,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = context.getString(R.string.widget_this_week),
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            if (showStreakPill) {
                Column(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.primaryContainer)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${snapshot.dayStreak}d",
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = context.getString(R.string.day_streak),
                        style = TextStyle(
                            color = GlanceTheme.colors.onPrimaryContainer,
                            fontSize = 10.sp
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        if (showQuickList) {
            Spacer(modifier = GlanceModifier.height(10.dp))
            snapshot.recentExercises.take(2).forEach { exercise ->
                val launchIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(WorkoutService.EXTRA_EXERCISE_ID, exercise.id)
                }
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .background(GlanceTheme.colors.secondaryContainer)
                        .cornerRadius(14.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clickable(actionStartActivity(launchIntent)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exercise.name,
                        style = TextStyle(
                            color = GlanceTheme.colors.onSecondaryContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Text(
                        text = context.getString(R.string.widget_start),
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
