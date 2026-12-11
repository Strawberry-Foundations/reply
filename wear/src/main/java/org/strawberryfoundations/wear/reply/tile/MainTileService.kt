package org.strawberryfoundations.wear.reply.tile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.PlatformEventSources
import androidx.wear.protolayout.material3.CardDefaults.filledTonalCardColors
import androidx.wear.protolayout.material3.CircularProgressIndicatorDefaults
import androidx.wear.protolayout.material3.GraphicDataCardDefaults.constructGraphic
import androidx.wear.protolayout.material3.PrimaryLayoutMargins
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.circularProgressIndicator
import androidx.wear.protolayout.material3.graphicDataCard
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.materialScope
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.material3.textEdgeButton
import androidx.wear.protolayout.types.layoutString
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import com.google.android.horologist.annotations.ExperimentalHorologistApi
import com.google.android.horologist.tiles.SuspendingTileService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.wear.reply.MainActivity
import org.strawberryfoundations.wear.reply.R

private const val RESOURCES_VERSION = "2"
private const val ICON_ID = "ic_workout"

data class WorkoutTileState(
    val title: String,
    val primaryText: String,
    val secondaryText: String,
    val progress: Float,
    val actionLabel: String,
    val activeExerciseId: Long? = null,
    val quickStartExerciseId: Long? = null
)

@OptIn(ExperimentalHorologistApi::class)
class MainTileService : SuspendingTileService() {

    override suspend fun resourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ResourceBuilders.Resources = ReplyTileRenderer.resources(this)

    override suspend fun tileRequest(
        requestParams: RequestBuilders.TileRequest
    ): TileBuilders.Tile {
        val state = loadTileState()

        return TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(60_000L)
            .setTileTimeline(
                TimelineBuilders.Timeline.Builder().addTimelineEntry(
                    TimelineBuilders.TimelineEntry.Builder().setLayout(
                        LayoutElementBuilders.Layout.Builder()
                            .setRoot(
                                ReplyTileRenderer.layout(
                                    context = this,
                                    deviceParameters = requestParams.deviceConfiguration,
                                    data = state
                                )
                            )
                            .build()
                    ).build()
                ).build()
            ).build()
    }

    private suspend fun loadTileState(): WorkoutTileState = withContext(Dispatchers.IO) {
        val db = AppDatabase.getInstance(applicationContext)
        val sessionDao = db.workoutSessionDao()
        val exerciseDao = db.trainingDao()

        val activeSession = sessionDao.getActiveSessionOnce()
        if (activeSession != null) {
            val exercise = exerciseDao.getById(activeSession.exerciseId)
            val totalSets = activeSession.totalSets
            val primaryText = if (totalSets != null && totalSets > 0) {
                "${activeSession.setsCompleted} / $totalSets"
            } else {
                "${activeSession.setsCompleted} ${getString(R.string.sets)}"
            }
            val progress = if (totalSets != null && totalSets > 0) {
                (activeSession.setsCompleted.toFloat() / totalSets).coerceIn(0f, 1f)
            } else if (activeSession.setsCompleted > 0) {
                1f
            } else {
                0f
            }
            val isPaused = activeSession.status == SessionStatus.PAUSED
            return@withContext WorkoutTileState(
                title = getString(if (isPaused) R.string.training_paused else R.string.active_workout),
                primaryText = primaryText,
                secondaryText = exercise?.name ?: getString(R.string.workout),
                progress = progress,
                actionLabel = getString(R.string.s_continue),
                activeExerciseId = activeSession.exerciseId
            )
        }

        // Idle state: show weekly goal progress ring + 1-tap quick-launch for most recent exercise
        val settings = runCatching {
            SettingsDataStore(applicationContext).settingsFlow.first()
        }.getOrNull()
        val weeklyGoal = (settings?.weeklyGoalSessions ?: 4).coerceAtLeast(1)
        val exercises = exerciseDao.getAllIncludingArchivedOnce()
        val sessions = sessionDao.getAllOnce()
        val dashboard = WorkoutStats.computeGlobalDashboardStats(
            exercises = exercises,
            sessions = sessions,
            weeklyGoal = weeklyGoal
        )
        val recentExercises = exerciseDao.getRecentExercisesOnce(limit = 3)
        val quickExercise = recentExercises.firstOrNull()
        val weeklyProgress = (dashboard.sessionsThisWeek.toFloat() / weeklyGoal).coerceIn(0f, 1f)

        if (quickExercise != null) {
            return@withContext WorkoutTileState(
                title = getString(R.string.tile_this_week, dashboard.sessionsThisWeek, weeklyGoal),
                primaryText = "${dashboard.sessionsThisWeek}/$weeklyGoal",
                secondaryText = quickExercise.name,
                progress = weeklyProgress,
                actionLabel = getString(R.string.tile_quick_start),
                quickStartExerciseId = quickExercise.id
            )
        }

        val exerciseCount = exerciseDao.countActiveExercises()
        WorkoutTileState(
            title = getString(R.string.app_name),
            primaryText = exerciseCount.toString(),
            secondaryText = getString(R.string.workouts),
            progress = weeklyProgress,
            actionLabel = getString(R.string.tile_start)
        )
    }
}

object ReplyTileRenderer {

    fun layout(
        context: Context,
        deviceParameters: DeviceParameters,
        data: WorkoutTileState
    ): LayoutElement = materialScope(context, deviceParameters) {
        val cardClick = launchAppClickable(
            context = context,
            exerciseId = data.activeExerciseId,
            quickStart = false
        )
        val actionClick = launchAppClickable(
            context = context,
            exerciseId = data.activeExerciseId ?: data.quickStartExerciseId,
            quickStart = data.activeExerciseId == null && data.quickStartExerciseId != null
        )

        primaryLayout(
            titleSlot = { text(data.title.layoutString) },
            margins = PrimaryLayoutMargins.MIN_PRIMARY_LAYOUT_MARGIN,
            mainSlot = {
                graphicDataCard(
                    onClick = cardClick,
                    height = expand(),
                    colors = filledTonalCardColors(),
                    title = {
                        text(
                            data.primaryText.layoutString,
                            typography = if (deviceParameters.screenWidthDp > 200) {
                                Typography.DISPLAY_MEDIUM
                            } else {
                                Typography.DISPLAY_SMALL
                            }
                        )
                    },
                    content = {
                        text(
                            data.secondaryText.layoutString,
                            typography = Typography.TITLE_SMALL
                        )
                    },
                    horizontalAlignment = LayoutElementBuilders.HORIZONTAL_ALIGN_END,
                    graphic = {
                        constructGraphic(
                            mainContent = {
                                circularProgressIndicator(
                                    staticProgress = data.progress,
                                    dynamicProgress = DynamicFloat.onCondition(
                                        PlatformEventSources.isLayoutVisible()
                                    )
                                        .use(data.progress)
                                        .elseUse(0f)
                                        .animate(CircularProgressIndicatorDefaults.recommendedAnimationSpec),
                                    startAngleDegrees = 200f,
                                    endAngleDegrees = 520f
                                )
                            },
                            iconContent = {
                                icon(ICON_ID)
                            }
                        )
                    }
                )
            },
            bottomSlot = {
                textEdgeButton(onClick = actionClick) {
                    text(data.actionLabel.layoutString)
                }
            }
        )
    }

    fun resources(context: Context): ResourceBuilders.Resources {
        return ResourceBuilders.Resources.Builder()
            .setVersion(RESOURCES_VERSION)
            .addIdToImageMapping(
                ICON_ID,
                ResourceBuilders.ImageResource.Builder()
                    .setAndroidResourceByResId(
                        ResourceBuilders.AndroidImageResourceByResId.Builder()
                            .setResourceId(R.drawable.ic_tile_workout)
                            .build()
                    ).build()
            ).build()
    }

    private fun launchAppClickable(
        context: Context,
        exerciseId: Long? = null,
        quickStart: Boolean = false
    ): ModifiersBuilders.Clickable {
        val activityBuilder = ActionBuilders.AndroidActivity.Builder()
            .setPackageName(context.packageName)
            .setClassName("org.strawberryfoundations.wear.reply.MainActivity")

        if (exerciseId != null && exerciseId > 0L) {
            activityBuilder.addKeyToExtraMapping(
                MainActivity.EXTRA_EXERCISE_ID,
                ActionBuilders.AndroidLongExtra.Builder()
                    .setValue(exerciseId)
                    .build()
            )
        }
        if (quickStart) {
            activityBuilder.addKeyToExtraMapping(
                MainActivity.EXTRA_QUICK_START,
                ActionBuilders.AndroidBooleanExtra.Builder()
                    .setValue(true)
                    .build()
            )
        }

        return ModifiersBuilders.Clickable.Builder()
            .setOnClick(
                ActionBuilders.LaunchAction.Builder()
                    .setAndroidActivity(activityBuilder.build())
                    .build()
            ).build()
    }
}
