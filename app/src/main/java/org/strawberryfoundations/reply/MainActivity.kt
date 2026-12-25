package org.strawberryfoundations.reply

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import org.strawberryfoundations.reply.sync.AutoSyncManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.DevicesWearables
import org.strawberryfoundations.material.symbols.filled.Exercise
import org.strawberryfoundations.material.symbols.outlined.DevicesWearables
import org.strawberryfoundations.material.symbols.outlined.Exercise
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.core.util.darkenColor
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.service.WorkoutService
import org.strawberryfoundations.reply.ui.theme.AppTheme
import org.strawberryfoundations.reply.ui.views.ActiveExercise
import org.strawberryfoundations.reply.ui.views.ChangelogView
import org.strawberryfoundations.reply.ui.views.DebugView
import org.strawberryfoundations.reply.ui.views.DeviceView
import org.strawberryfoundations.reply.ui.views.ExerciseDetail
import org.strawberryfoundations.reply.ui.views.SettingsView
import org.strawberryfoundations.reply.ui.views.StatsDashboardView
import org.strawberryfoundations.reply.ui.views.TrainingView
import org.strawberryfoundations.reply.widget.ReplyGlanceWidget

// Type-safe Compose Navigation routes
@Serializable
data object MainRoute

@Serializable
data class ExerciseDetailRoute(val exerciseId: Long)

@Serializable
data class ActiveExerciseRoute(val exerciseId: Long)

@Serializable
data object DebugRoute

@Serializable
data object ChangelogRoute

class MainActivity : ComponentActivity() {
    private lateinit var appSettings: SettingsDataStore

    private val _pendingExerciseId = MutableStateFlow<Long?>(null)
    val pendingExerciseId: StateFlow<Long?> = _pendingExerciseId.asStateFlow()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully by Android NotificationManager */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appSettings = SettingsDataStore(applicationContext)

        WorkoutService.onSessionFinishedCallback = { ctx ->
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { ReplyGlanceWidget.refresh(ctx) }
            }
        }

        requestNotificationPermissionIfNeeded()
        handleDeepLinkIntent(intent)

        setContent {
            MainViewWithPersistence(
                appSettings = appSettings,
                pendingExerciseIdFlow = pendingExerciseId,
                onPendingExerciseConsumed = { _pendingExerciseId.value = null }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        AutoSyncManager.flushPendingSyncIfNeeded(applicationContext)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val exerciseId = intent?.getLongExtra(WorkoutService.EXTRA_EXERCISE_ID, -1L) ?: -1L
        if (exerciseId > 0L) {
            _pendingExerciseId.value = exerciseId
            intent?.removeExtra(WorkoutService.EXTRA_EXERCISE_ID)
            intent?.removeExtra(WorkoutService.EXTRA_SESSION_ID)
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
fun MainViewWithPersistence(
    appSettings: SettingsDataStore,
    pendingExerciseIdFlow: StateFlow<Long?> = MutableStateFlow(null),
    onPendingExerciseConsumed: () -> Unit = {}
) {
    val settings by appSettings.settingsFlow.collectAsState(initial = AppSettings())
    val scope = rememberCoroutineScope()

    AppTheme(dynamicColor = settings.useDynamicColors) {
        MainView(
            settings = settings,
            onSettingsChange = { update ->
                scope.launch {
                    appSettings.updateSettings(update)
                }
            },
            pendingExerciseIdFlow = pendingExerciseIdFlow,
            onPendingExerciseConsumed = onPendingExerciseConsumed
        )
    }
}

@OptIn(
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun MainView(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    pendingExerciseIdFlow: StateFlow<Long?> = MutableStateFlow(null),
    onPendingExerciseConsumed: () -> Unit = {},
    exerciseViewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val context = LocalContext.current

    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    val navController = rememberNavController()
    val pendingExerciseId by pendingExerciseIdFlow.collectAsState()
    val activeSession by sessionViewModel.activeSession.collectAsState()
    var hasAutoNavigatedToSession by rememberSaveable { mutableStateOf(false) }

    // Navigate when notification or widget deep-link delivers an exerciseId
    LaunchedEffect(pendingExerciseId) {
        val targetExerciseId = pendingExerciseId
        if (targetExerciseId != null && targetExerciseId > 0L) {
            SessionManager.bindService(context)
            navController.navigate(ActiveExerciseRoute(targetExerciseId)) {
                launchSingleTop = true
            }
            hasAutoNavigatedToSession = true
            onPendingExerciseConsumed()
        }
    }

    // Resume an existing active session once on initial launch
    LaunchedEffect(activeSession?.id) {
        val session = activeSession
        if (session != null && !hasAutoNavigatedToSession) {
            SessionManager.bindService(context)
            navController.navigate(ActiveExerciseRoute(session.exerciseId)) {
                launchSingleTop = true
            }
            hasAutoNavigatedToSession = true
        }
    }

    val items = listOf(
        stringResource(R.string.workout),
        stringResource(R.string.dashboard),
        stringResource(R.string.device),
        stringResource(R.string.settings),
    )

    val selectedIcons = listOf(
        MaterialSymbols.Filled.Exercise,
        Icons.Filled.BarChart,
        MaterialSymbols.Filled.DevicesWearables,
        Icons.Filled.Settings,
    )
    val unselectedIcons = listOf(
        MaterialSymbols.Outlined.Exercise,
        Icons.Outlined.BarChart,
        MaterialSymbols.Outlined.DevicesWearables,
        Icons.Outlined.Settings,
    )

    val navBarColor = NavigationBarDefaults.containerColor

    NavHost(
        navController = navController,
        startDestination = MainRoute,
        modifier = Modifier
            .fillMaxSize()
            .background(color = MaterialTheme.colorScheme.background),
        enterTransition = {
            fadeIn(tween(260)) + slideInHorizontally(
                initialOffsetX = { it / 8 },
                animationSpec = tween(260)
            )
        },
        exitTransition = {
            fadeOut(tween(260)) + slideOutHorizontally(
                targetOffsetX = { -it / 10 },
                animationSpec = tween(260)
            )
        },
        popEnterTransition = {
            fadeIn(tween(260)) + slideInHorizontally(
                initialOffsetX = { -it / 8 },
                animationSpec = tween(260)
            )
        },
        popExitTransition = {
            fadeOut(tween(260)) + slideOutHorizontally(
                targetOffsetX = { it / 10 },
                animationSpec = tween(260)
            )
        }
    ) {
        composable<MainRoute> {
            NavigationSuiteScaffold(
                navigationSuiteItems = {
                    items.forEachIndexed { index, item ->
                        item(
                            icon = {
                                Icon(
                                    imageVector = if (selectedItem == index) {
                                        selectedIcons[index]
                                    } else {
                                        unselectedIcons[index]
                                    },
                                    contentDescription = item
                                )
                            },
                            label = {
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontSize = 12.sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            selected = selectedItem == index,
                            onClick = { selectedItem = index }
                        )
                    }
                }
            ) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        CenterAlignedTopAppBar(
                            navigationIcon = {
                                AnimatedContent(
                                    targetState = selectedItem,
                                    label = "topBarIcon"
                                ) { index ->
                                    Icon(
                                        imageVector = selectedIcons[index],
                                        contentDescription = items[index],
                                        modifier = Modifier
                                            .padding(start = 16.dp, end = 12.dp)
                                            .size(24.dp),
                                    )
                                }
                            },
                            title = {
                                AnimatedContent(
                                    targetState = selectedItem,
                                    transitionSpec = {
                                        fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                                    },
                                    label = "topBarTitle"
                                ) { index ->
                                    if (index == 0) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Reply",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 24.sp
                                            )
                                            Text(
                                                text = "+",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontSize = 24.sp,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = items[index],
                                            style = MaterialTheme.typography.labelLarge,
                                            fontSize = 22.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = navBarColor,
                                scrolledContainerColor = navBarColor
                            )
                        )
                    }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = selectedItem,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .background(MaterialTheme.colorScheme.background),
                        label = "mainTabContent"
                    ) { index ->
                        when (index) {
                            0 -> TrainingView(
                                settings = settings,
                                onExerciseClick = { exerciseId ->
                                    navController.navigate(ExerciseDetailRoute(exerciseId))
                                },
                                onActiveSessionClick = { exerciseId ->
                                    navController.navigate(ActiveExerciseRoute(exerciseId)) {
                                        launchSingleTop = true
                                    }
                                }
                            )
                            1 -> StatsDashboardView(
                                settings = settings,
                                onExerciseClick = { exerciseId ->
                                    navController.navigate(ExerciseDetailRoute(exerciseId))
                                }
                            )
                            2 -> DeviceView(
                                settings = settings
                            )
                            3 -> SettingsView(
                                settings = settings,
                                onSettingsChange = onSettingsChange,
                                onDebugClick = {
                                    navController.navigate(DebugRoute)
                                },
                                onChangelogClick = {
                                    navController.navigate(ChangelogRoute)
                                }
                            )
                        }
                    }
                }
            }
        }

        composable<ExerciseDetailRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ExerciseDetailRoute>()
            val trainings by exerciseViewModel.trainings.collectAsState()
            val archived by exerciseViewModel.archivedTrainings.collectAsState()
            val exercise = (trainings + archived).firstOrNull { it.id == route.exerciseId }

            if (exercise == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator()
                }
                return@composable
            }

            val rawCardColor = hexToColor(exercise.color)
            val appBarColor = remember(rawCardColor) { darkenColor(rawCardColor, 0.55f) }
            val textColor = remember(appBarColor) {
                if (appBarColor.luminance() > 0.5f) Color.Black else Color.White
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        title = {
                            Text(
                                text = exercise.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = appBarColor,
                            titleContentColor = textColor,
                            navigationIconContentColor = textColor,
                            actionIconContentColor = textColor
                        )
                    )
                }
            ) { innerPadding ->
                Column(modifier = Modifier.padding(innerPadding)) {
                    ExerciseDetail(
                        exercise = exercise,
                        onStartTraining = { exerciseToStart ->
                            navController.navigate(ActiveExerciseRoute(exerciseToStart.id)) {
                                launchSingleTop = true
                            }
                        },
                        settings = settings,
                        onExerciseDelete = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }

        composable<ActiveExerciseRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ActiveExerciseRoute>()

            ActiveExercise(
                sessionId = route.exerciseId,
                settings = settings,
                onSessionComplete = {
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        composable<DebugRoute> {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        title = {
                            Text(
                                text = stringResource(R.string.debug_sessions_title),
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    DebugView(
                        exerciseVm = viewModel()
                    )
                }
            }
        }

        composable<ChangelogRoute> {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    CenterAlignedTopAppBar(
                        navigationIcon = {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Newspaper,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.whats_new),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    ChangelogView()
                }
            }
        }
    }
}

@Preview(showSystemUi = true)
@Composable
fun DefaultPreview() {
    val previewSettings = AppSettings(
        useDynamicColors = true,
    )

    AppTheme(dynamicColor = previewSettings.useDynamicColors) {
        MainView(
            settings = previewSettings,
            onSettingsChange = {}
        )
    }
}
