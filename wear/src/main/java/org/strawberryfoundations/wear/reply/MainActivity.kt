@file:OptIn(ExperimentalFoundationApi::class)

package org.strawberryfoundations.wear.reply

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.navArgument
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.PagerDefaults
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.foundation.rememberAmbientModeManager
import androidx.wear.compose.material3.AnimatedPage
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.HorizontalPagerScaffold
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PagerScaffoldDefaults
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.TimeText
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import androidx.wear.compose.ui.tooling.preview.WearPreviewFontScales
import kotlinx.coroutines.launch
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.util.Cookie4Shape
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.sync.AutoSyncManager
import org.strawberryfoundations.wear.reply.services.WorkoutService
import org.strawberryfoundations.wear.reply.ui.theme.AppTheme
import org.strawberryfoundations.wear.reply.ui.views.ActiveExerciseScreen
import org.strawberryfoundations.wear.reply.ui.views.ChangelogView
import org.strawberryfoundations.wear.reply.ui.views.DeviceView
import org.strawberryfoundations.wear.reply.ui.views.ExerciseDetail
import org.strawberryfoundations.wear.reply.ui.views.ExerciseHistory
import org.strawberryfoundations.wear.reply.ui.views.ExerciseStatistics
import org.strawberryfoundations.wear.reply.ui.views.SettingsView
import org.strawberryfoundations.wear.reply.ui.views.TrainingView

data class DeepLinkTarget(
    val sessionId: Long = -1L,
    val exerciseId: Long = -1L,
    val quickStart: Boolean = false,
    val token: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private lateinit var appSettings: SettingsDataStore
    private var deepLinkTarget by mutableStateOf<DeepLinkTarget?>(null)

    private val permissionsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { /* Gracefully degrade if permissions are denied */ }

    companion object {
        const val EXTRA_SESSION_ID = "SESSION_ID"
        const val EXTRA_EXERCISE_ID = "EXERCISE_ID"
        const val EXTRA_QUICK_START = "QUICK_START"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        appSettings = SettingsDataStore(applicationContext)
        requestRuntimePermissionsIfNeeded()
        handleIntent(intent)

        setContent {
            val ambientModeManager = rememberAmbientModeManager()
            CompositionLocalProvider(LocalAmbientModeManager provides ambientModeManager) {
                MainViewWithPersistence(
                    appSettings = appSettings,
                    deepLinkTarget = deepLinkTarget,
                    onDeepLinkConsumed = { deepLinkTarget = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        AutoSyncManager.flushPendingSyncIfNeeded(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        val exerciseId = intent.getLongExtra(EXTRA_EXERCISE_ID, -1L)
        val quickStart = intent.getBooleanExtra(EXTRA_QUICK_START, false)
        if (sessionId > 0L || exerciseId > 0L) {
            deepLinkTarget = DeepLinkTarget(
                sessionId = sessionId,
                exerciseId = exerciseId,
                quickStart = quickStart
            )
            intent.removeExtra(EXTRA_SESSION_ID)
            intent.removeExtra(EXTRA_EXERCISE_ID)
            intent.removeExtra(EXTRA_QUICK_START)
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.BODY_SENSORS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.BODY_SENSORS)
            }
        }
        if (needed.isNotEmpty()) {
            permissionsLauncher.launch(needed.toTypedArray())
        }
    }
}

@Composable
fun MainViewWithPersistence(
    appSettings: SettingsDataStore,
    deepLinkTarget: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {}
) {
    val settingsState = appSettings.settingsFlow.collectAsState(initial = null)
    val scope = rememberCoroutineScope()

    if (settingsState.value == null) {
        AppTheme(dynamicColor = true) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(modifier = Modifier.size(36.dp))
            }
        }
        return
    }

    AppTheme(dynamicColor = settingsState.value!!.useDynamicColors) {
        MainView(
            settingsState = settingsState,
            onSettingsChange = { update ->
                scope.launch {
                    appSettings.updateSettings(update)
                }
            },
            deepLinkTarget = deepLinkTarget,
            onDeepLinkConsumed = onDeepLinkConsumed
        )
    }
}

@Composable
fun MainView(
    settingsState: androidx.compose.runtime.State<AppSettings?>,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    deepLinkTarget: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = 1) { 3 }
    val navController = rememberSwipeDismissableNavController()
    val trainings by viewModel.trainings.collectAsState()

    var activeRoutinePlan by remember { mutableStateOf<WorkoutPlan?>(null) }
    var activeRoutineExerciseIds by remember { mutableStateOf<List<Long>>(emptyList()) }
    var activeRoutineIndex by remember { mutableIntStateOf(0) }

    fun launchExerciseSession(exerciseId: Long, planId: Long? = null) {
        val exercise = trainings.firstOrNull { it.id == exerciseId } ?: return
        val newSession = WorkoutSession(
            exerciseId = exercise.id,
            currentWeight = exercise.weight ?: 0.0,
            status = SessionStatus.ACTIVE,
            planId = planId
        )
        sessionViewModel.insert(newSession) { sessionId ->
            WorkoutService.startService(context, newSession.copy(id = sessionId))
        }
        navController.navigate("activeExercise/${exercise.id}") {
            popUpTo("main") { inclusive = false }
            launchSingleTop = true
        }
    }

    LaunchedEffect(deepLinkTarget?.token, trainings.size) {
        val target = deepLinkTarget ?: return@LaunchedEffect
        val activeSession = sessionViewModel.getActiveSessionOnce()
        val targetSession = if (target.sessionId > 0L) {
            sessionViewModel.getSessionByIdOnce(target.sessionId)
        } else {
            null
        }
        val activeExerciseId = when {
            target.exerciseId > 0L && activeSession?.exerciseId == target.exerciseId -> target.exerciseId
            targetSession != null && (targetSession.status == SessionStatus.ACTIVE || targetSession.status == SessionStatus.PAUSED) -> targetSession.exerciseId
            else -> null
        }

        if (activeExerciseId != null && activeExerciseId > 0L) {
            val currentRoute = navController.currentBackStackEntry?.destination?.route
            val currentArg = navController.currentBackStackEntry?.arguments?.getLong("exerciseId")
            if (currentRoute != "activeExercise/{exerciseId}" || currentArg != activeExerciseId) {
                navController.navigate("activeExercise/$activeExerciseId") {
                    popUpTo("main") { inclusive = false }
                    launchSingleTop = true
                }
            }
            onDeepLinkConsumed()
        } else if (target.exerciseId > 0L && target.quickStart) {
            val exercise = trainings.firstOrNull { it.id == target.exerciseId }
            if (exercise != null) {
                if (activeSession == null) {
                    launchExerciseSession(exercise.id)
                } else {
                    navController.navigate("activeExercise/${activeSession.exerciseId}") {
                        popUpTo("main") { inclusive = false }
                        launchSingleTop = true
                    }
                }
                onDeepLinkConsumed()
            }
        } else if (target.exerciseId > 0L) {
            navController.navigate("exerciseDetail/${target.exerciseId}") {
                popUpTo("main") { inclusive = false }
                launchSingleTop = true
            }
            onDeepLinkConsumed()
        } else {
            onDeepLinkConsumed()
        }
    }

    AppScaffold(
        timeText = { TimeText() }
    ) {
        SwipeDismissableNavHost(
            navController = navController,
            startDestination = "main"
        ) {
            // Navigation Route: main
            composable(route = "main") {
                HorizontalPagerScaffold(pagerState = pagerState) {
                    HorizontalPager(
                        state = pagerState,
                        key = { it },
                        beyondViewportPageCount = 1,
                        flingBehavior = PagerDefaults.snapFlingBehavior(
                            state = pagerState,
                            maxFlingPages = 1,
                            snapPositionalThreshold = PagerScaffoldDefaults.HighSnapPositionalThreshold,
                            snapAnimationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                        ),
                        rotaryScrollableBehavior = null,
                    ) { page ->
                        AnimatedPage(pageIndex = page, pagerState = pagerState) {
                            val settings = settingsState.value!!
                            when (page) {
                                0 -> DeviceView(
                                    settings = settings,
                                    onSettingsChange = onSettingsChange
                                )
                                1 -> TrainingView(
                                    settings = settings,
                                    onExerciseClick = { exerciseId ->
                                        navController.navigate("exerciseDetail/$exerciseId")
                                    },
                                    onActiveWorkoutClick = { exerciseId ->
                                        navController.navigate("activeExercise/$exerciseId")
                                    },
                                    onStartRoutine = { plan ->
                                        val validIds = plan.decodedItems().mapNotNull { item ->
                                            trainings.firstOrNull { ex ->
                                                (item.exerciseSyncId.isNotBlank() && ex.syncId == item.exerciseSyncId) ||
                                                    (item.exerciseId > 0L && ex.id == item.exerciseId)
                                            }?.id
                                        }.distinct()
                                        if (validIds.isNotEmpty()) {
                                            activeRoutinePlan = plan
                                            activeRoutineExerciseIds = validIds
                                            activeRoutineIndex = 0
                                            launchExerciseSession(validIds.first(), planId = plan.id)
                                        }
                                    }
                                )
                                2 -> SettingsView(
                                    settings = settings,
                                    onSettingsChange = onSettingsChange,
                                    onNavigateToChangelog = {
                                        navController.navigate("changelog")
                                    },
                                    onNavigateToUrlQrCode = { assetId ->
                                        navController.navigate("qrcode/${assetId}")
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Navigation Route: exerciseDetail/{exerciseId}
            composable(
                route = "exerciseDetail/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
            ) { it ->
                val exerciseId = it.arguments?.getLong("exerciseId")
                val exercise = trainings.firstOrNull { it.id == exerciseId }

                if (exercise == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                    return@composable
                }

                val settings = settingsState.value!!

                ExerciseDetail(
                    exercise = exercise,
                    onStartTraining = { exerciseToStart ->
                        activeRoutinePlan = null
                        activeRoutineExerciseIds = emptyList()
                        activeRoutineIndex = 0
                        navController.navigate("activeExercise/${exerciseToStart.id}")
                    },
                    onTrainingDelete = {
                        navController.popBackStack("main", inclusive = false)
                    },
                    onNavigateToStatistics = { id ->
                        navController.navigate("exerciseStatistics/$id")
                    },
                    onNavigateToHistory = { id ->
                        navController.navigate("exerciseHistory/$id")
                    },
                    settings = settings,
                )
            }

            // Navigation Route: exerciseStatistics/{exerciseId}
            composable(
                route = "exerciseStatistics/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getLong("exerciseId") ?: return@composable

                ExerciseStatistics(
                    exerciseId = exerciseId
                )
            }

            // Navigation Route: exerciseHistory/{exerciseId}
            composable(
                route = "exerciseHistory/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getLong("exerciseId") ?: return@composable

                ExerciseHistory(
                    exerciseId = exerciseId
                )
            }

            // Navigation Route: activeExercise/{exerciseId}
            composable(
                route = "activeExercise/{exerciseId}",
                arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
            ) { backStackEntry ->
                val exerciseId = backStackEntry.arguments?.getLong("exerciseId") ?: return@composable
                val settings = settingsState.value!!

                val nextRoutineExerciseId = if (
                    activeRoutinePlan != null &&
                    activeRoutineExerciseIds.getOrNull(activeRoutineIndex) == exerciseId &&
                    activeRoutineIndex + 1 < activeRoutineExerciseIds.size
                ) {
                    activeRoutineExerciseIds[activeRoutineIndex + 1]
                } else {
                    null
                }
                val nextRoutineExerciseName = nextRoutineExerciseId?.let { nextId ->
                    trainings.firstOrNull { it.id == nextId }?.name
                }

                ActiveExerciseScreen(
                    exerciseId = exerciseId,
                    settings = settings,
                    routineProgress = if (activeRoutinePlan != null && activeRoutineExerciseIds.isNotEmpty()) {
                        (activeRoutineIndex + 1) to activeRoutineExerciseIds.size
                    } else {
                        null
                    },
                    nextRoutineExerciseName = nextRoutineExerciseName,
                    onAdvanceRoutine = if (nextRoutineExerciseId != null) {
                        {
                            val plan = activeRoutinePlan
                            activeRoutineIndex += 1
                            launchExerciseSession(nextRoutineExerciseId, planId = plan?.id)
                        }
                    } else null,
                    onComplete = {
                        activeRoutinePlan = null
                        activeRoutineExerciseIds = emptyList()
                        activeRoutineIndex = 0
                        navController.popBackStack("main", inclusive = false)
                    }
                )
            }

            // Navigation Route: changelog
            composable(route = "changelog") {
                ChangelogView()
            }

            composable(
                route = "qrcode/{assetId}",
                arguments = listOf(navArgument("assetId") { type = NavType.IntType })
            ) { backStackEntry ->
                val assetId = backStackEntry.arguments?.getInt("assetId") ?: 0

                ScreenScaffold { contentPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(contentPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = assetId),
                            contentDescription = "QR Code for $assetId",
                            modifier = Modifier
                                .size(180.dp)
                                .clip(Cookie4Shape)
                                .background(Color.White)
                                .padding(20.dp)
                        )
                    }
                }
            }
        }
    }
}

// Previews
val previewSettings = AppSettings(
    useDynamicColors = true,
    useHapticFeedback = true
)


@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun TrainingViewPreview() {
    AppTheme {
        TrainingView(
            settings = previewSettings,
            onExerciseClick = {}
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun DeviceViewPreview() {
    AppTheme {
        DeviceView(
            settings = previewSettings
        )
    }
}

@WearPreviewDevices
@WearPreviewFontScales
@Composable
fun SettingsViewPreview() {
    AppTheme {
        SettingsView(
            settings = previewSettings,
            onSettingsChange = {},
            onNavigateToChangelog = {},
            onNavigateToUrlQrCode = {}
        )
    }
}
