@file:OptIn(ExperimentalFoundationApi::class)

package org.strawberryfoundations.wear.reply

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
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
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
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
    val token: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private lateinit var appSettings: SettingsDataStore
    private var deepLinkTarget by mutableStateOf<DeepLinkTarget?>(null)

    companion object {
        const val EXTRA_SESSION_ID = "SESSION_ID"
        const val EXTRA_EXERCISE_ID = "EXERCISE_ID"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        appSettings = SettingsDataStore(applicationContext)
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

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
        val exerciseId = intent.getLongExtra(EXTRA_EXERCISE_ID, -1L)
        if (sessionId > 0L || exerciseId > 0L) {
            deepLinkTarget = DeepLinkTarget(sessionId = sessionId, exerciseId = exerciseId)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
                ContainedLoadingIndicator(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                )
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainView(
    settingsState: androidx.compose.runtime.State<AppSettings?>,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    deepLinkTarget: DeepLinkTarget? = null,
    onDeepLinkConsumed: () -> Unit = {},
    viewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val pagerState = rememberPagerState(initialPage = 1) { 3 }
    val navController = rememberSwipeDismissableNavController()

    LaunchedEffect(deepLinkTarget?.token) {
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
        } else if (target.exerciseId > 0L) {
            navController.navigate("exerciseDetail/${target.exerciseId}") {
                popUpTo("main") { inclusive = false }
                launchSingleTop = true
            }
        }
        onDeepLinkConsumed()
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
                val trainings by viewModel.trainings.collectAsState()
                val exercise = trainings.firstOrNull { it.id == exerciseId }

                if (exercise == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        ContainedLoadingIndicator(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    return@composable
                }

                val settings = settingsState.value!!

                ExerciseDetail(
                    exercise = exercise,
                    onStartTraining = { exerciseToStart ->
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

                ActiveExerciseScreen(
                    exerciseId = exerciseId,
                    settings = settings,
                    onComplete = { navController.popBackStack() }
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
                                .clip(MaterialShapes.Cookie4Sided.toShape())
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
