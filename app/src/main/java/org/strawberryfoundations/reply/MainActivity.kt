package org.strawberryfoundations.reply

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import org.strawberryfoundations.material.symbols.MaterialSymbols
import org.strawberryfoundations.material.symbols.filled.DevicesWearables
import org.strawberryfoundations.material.symbols.filled.Exercise
import org.strawberryfoundations.material.symbols.outlined.DevicesWearables
import org.strawberryfoundations.material.symbols.outlined.Exercise
import org.strawberryfoundations.reply.core.AppSettings
import org.strawberryfoundations.reply.core.SettingsDataStore
import org.strawberryfoundations.reply.room.viewmodels.ExerciseViewModel
import org.strawberryfoundations.reply.room.viewmodels.WorkoutSessionViewModel
import org.strawberryfoundations.reply.service.SessionManager
import org.strawberryfoundations.reply.core.util.darkenColor
import org.strawberryfoundations.reply.core.util.hexToColor
import org.strawberryfoundations.reply.ui.theme.AppTheme
import org.strawberryfoundations.reply.ui.views.ActiveExercise
import org.strawberryfoundations.reply.ui.views.ChangelogView
import org.strawberryfoundations.reply.ui.views.DebugView
import org.strawberryfoundations.reply.ui.views.DeviceView
import org.strawberryfoundations.reply.ui.views.ExerciseDetail
import org.strawberryfoundations.reply.ui.views.SettingsView
import org.strawberryfoundations.reply.ui.views.TrainingView


// Class: MainActivity
class MainActivity : ComponentActivity() {
    private lateinit var appSettings: SettingsDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        appSettings = SettingsDataStore(applicationContext)

        setContent {
            MainViewWithPersistence(appSettings)
        }
    }
}

// Composable: MainViewWithPersistence
@Composable
fun MainViewWithPersistence(appSettings: SettingsDataStore) {
    val settings by appSettings.settingsFlow.collectAsState(initial = AppSettings())
    val scope = rememberCoroutineScope()

    AppTheme(dynamicColor = settings.useDynamicColors) {
        MainView(
            settings = settings,
            onSettingsChange = { update ->
                scope.launch {
                    appSettings.updateSettings(update)
                }
            }
        )
    }
}

// Composable: MainView
@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun MainView(
    settings: AppSettings,
    onSettingsChange: (AppSettings.() -> AppSettings) -> Unit,
    exerciseViewModel: ExerciseViewModel = viewModel(),
    sessionViewModel: WorkoutSessionViewModel = viewModel(),
) {
    val context = LocalContext.current

    var selectedItem by rememberSaveable { mutableIntStateOf(0) }
    val navController = rememberNavController()

    var hasNavigatedToSession by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (context is ComponentActivity) {
            val intentSessionId = context.intent?.getLongExtra("navigate_to_session", -1L)
            if (intentSessionId != null && intentSessionId != -1L) {
                navController.navigate("activeExercise/$intentSessionId")
                context.intent?.removeExtra("navigate_to_session")
                hasNavigatedToSession = true
            } else {
                val currentSession = sessionViewModel.activeSession.value
                if (currentSession != null && !hasNavigatedToSession) {
                    SessionManager.bindService(context)
                    navController.navigate("activeExercise/${currentSession.id}")
                    hasNavigatedToSession = true
                }
            }
        }
    }

    val items = listOf(
        stringResource(R.string.workout),
        stringResource(R.string.device),
        stringResource(R.string.settings),
    )

    val selectedIcons = listOf(
        MaterialSymbols.Filled.Exercise,
        MaterialSymbols.Filled.DevicesWearables,
        Icons.Filled.Settings,
    )
    val unselectedIcons = listOf(
        MaterialSymbols.Outlined.Exercise,
        MaterialSymbols.Outlined.DevicesWearables,
        Icons.Outlined.Settings,
    )

    val navBarColor = NavigationBarDefaults.containerColor

    NavHost(
        navController = navController,
        startDestination = "main",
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
        // Navigation Route: main
        composable("main") {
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
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = navBarColor,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                        ) {
                            items.forEachIndexed { index, item ->
                                NavigationBarItem(
                                    modifier = Modifier.padding(horizontal = 4.dp),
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
                                    onClick = { selectedItem = index },
                                )
                            }
                        }
                    }
                },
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
                                navController.navigate("exerciseDetail/$exerciseId")
                            },
                            onActiveSessionClick = { exerciseId ->
                                navController.navigate("activeExercise/$exerciseId")
                            }
                        )
                        1 -> DeviceView(
                            settings = settings
                        )
                        2 -> SettingsView(
                            settings = settings,
                            onSettingsChange = onSettingsChange,
                            onDebugClick = {
                                navController.navigate("debug")
                            },
                            onChangelogClick = {
                                navController.navigate("changelog")
                            }
                        )
                    }
                }
            }
        }

        // Navigation Route: exerciseDetail/{exerciseId}
        composable(
            route = "exerciseDetail/{exerciseId}",
            arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
        ) { backStackEntry ->
            val exerciseId = backStackEntry.arguments?.getLong("exerciseId") ?: 0L
            val trainings by exerciseViewModel.trainings.collectAsState()
            val exercise = trainings.firstOrNull { it.id == exerciseId }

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
                            navController.navigate("activeExercise/${exerciseToStart.id}")
                        },
                        settings = settings,
                        onExerciseDelete = {
                            navController.popBackStack()
                        }
                    )
                }
            }
        }

        // Navigation Route: activeExercise/{exerciseId}
        composable(
            route = "activeExercise/{exerciseId}",
            arguments = listOf(navArgument("exerciseId") { type = NavType.LongType })
        ) { backStackEntry ->
            val exerciseId = backStackEntry.arguments?.getLong("exerciseId") ?: 0L

            ActiveExercise(
                sessionId = exerciseId,
                settings = settings,
                onSessionComplete = {
                    navController.popBackStack()
                },
                onBack = {
                    navController.popBackStack()
                }
            )
        }

        // Navigation Route: debug
        composable(route = "debug") {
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

        // Navigation Route: changelog
        composable(route = "changelog") {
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
