package org.strawberryfoundations.reply.core

/// This project uses 'semver' to manage its versioning. (MAJOR.MINOR.PATCH)
/// MAJOR version when you make incompatible API changes,
/// MINOR version when you add functionality in a backwards-compatible manner,
/// PATCH version when you make backwards-compatible bug fixes.

object Changelog {
    val entries = listOf(
        ChangelogEntry(
            version = "3.1.0",
            date = "Dec 25, 2026",
            changes = listOf(
                "[NEW] Added Smart Progression Advisor with 1-tap weight suggestions based on reps and RPE",
                "[NEW] Added offline WorkManager sync queue with automatic retry on reconnect",
                "[NEW] Added Workout Plans, Exercise Types, Set Types (Warm-up / Working / Drop / Failure), RPE, and Notes",
                "[NEW] Added Global Analytics Dashboard with weekly goal progress, streaks, muscle breakdown, and activity heatmap",
                "[NEW] Added CSV and JSON workout data export",
                "[UX] Added live PR detection with celebration banners and automatic exercise weight progression",
                "[PRJ] Added shared ReplyRepository layer, automatic 90-day tombstone cleanup, and consolidated Material Symbols in :core"
            )
        ),
        ChangelogEntry(
            version = "3.0.0",
            date = "Dec 10, 2026",
            changes = listOf(
                "[NEW] Added workout archiving and restoring",
                "[NEW] Added configurable auto rest timer and default rest duration in settings",
                "[NEW] Added +15s, skip rest, and remove set controls during active workouts",
                "[NEW] Added interactive progress and volume line charts in exercise details",
                "[UX] Improved wearable sync with conflict-free merging and reliable large snapshot transfer",
                "[UI] Redesigned Workout, Active Exercise, Device, and Settings screens with new weight stepper and empty states",
                "[FIX] Improved WorkoutService state synchronization and session recovery",
                "[PRJ] Unified mobile and Wear OS apps into one codebase with shared :core module",
                "[PRJ] Updated to Android 17 (SDK 37.2), AGP 9.5.3, Kotlin 2.5.0, and latest dependencies"
            )
        ),
        ChangelogEntry(
            version = "2.2.0",
            date = "Jun 8, 2026",
            changes = listOf(
                "[UI] Improved Changelog UI",
                "[UI] Improved My Device UI",
                "[UI] Improved Device Ping Snackbar UI/UX",
                "[FIX] Fix wrong/incorrect translations"
            )
        ),
        ChangelogEntry(
            version = "2.1.3",
            date = "Jun 7, 2026",
            changes = listOf(
                "[NEW] Added device ping when tapping on a connected node",
                "[PRJ] Android 17 support",
                "[PRJ] Dependency updates",
            )
        ),
        ChangelogEntry(
            version = "2.1.2",
            date = "Apr 23, 2026",
            changes = listOf(
                "[NEW] Added translations for debug view",
                "[NEW] Readded icon in TopAppBar",
                "[PRJ] Updated AGP to v9.2.0",
                "[PRJ] Dependency updates",
            )
        ),
        ChangelogEntry(
            version = "2.1.1",
            date = "Apr 7, 2026",
            changes = listOf(
                "[PRJ] Gradle build config update to match Google's AGP 9.x version",
            )
        ),
        ChangelogEntry(
            version = "2.1.0",
            date = "Apr 3, 2026",
            changes = listOf(
                "[NEW] New app logo",
                "[NEW] Current title from NavigationBar will now display in the CenterAlignedTopAppBar",
                "[UI] Adjusted icon size in the settings view",
                "[BUG] Fix wrong translation in active exercise view",
                "[PRJ] Updated AGP to v9.1.0",
                "[PRJ] Dependency updates",
            )
        ),
        ChangelogEntry(
            version = "2.0.1",
            date = "Feb 7, 2026",
            changes = listOf(
                "[NEW] Added session count to device sync page",
                "[UX] Improved haptic feedback",
                "[BUG] Fixed Backup import throwing import error",
                "[BUG] Fixed wrong font in DebugView",
            )
        ),
        ChangelogEntry(
            version = "2.0.0",
            date = "Feb 4, 2026",
            changes = listOf(
                "[NEW] New exercise view with detailed info",
                "[NEW] Added active exercise tracking to track your progress",
                "[UX] Improved syncing with wearable",
                "[UI] Redesigned user interface for better usability",
                "[UX] Added haptic feedback",
                "[FIX] Fixed using outdated fonts in some dialogs",
                "[PRJ] New branding",
                "[PRJ] Major code base refactoring",
                "[PRJ] For consistency and maintaining the app, both mobile and wearable app are using almost the same codebase",
                "[BUG] Bug fixes and performance improvements",
            )
        ),
    )
}
