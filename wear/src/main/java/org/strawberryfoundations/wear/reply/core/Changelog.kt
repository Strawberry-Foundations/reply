package org.strawberryfoundations.wear.reply.core

import org.strawberryfoundations.reply.core.ChangelogEntry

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
                "[NEW] Added Smart Progression Advisor with 1-tap weight suggestions in Active Workout",
                "[NEW] Upgraded Watchface Complication to display weekly goal progress and streak",
                "[NEW] Added offline WorkManager sync queue with automatic retry on reconnect",
                "[NEW] Added Workout Plans, Set Types, RPE tagging, and live PR haptics",
                "[PRJ] Added shared ReplyRepository layer, automatic 90-day tombstone cleanup, and consolidated Material Symbols in :core"
            )
        ),
        ChangelogEntry(
            version = "3.0.0",
            date = "Dec 10, 2026",
            changes = listOf(
                "[NEW] Added workout archiving and restoring",
                "[NEW] Added configurable auto rest timer and default rest duration in settings",
                "[UX] Improved smartphone sync with conflict-free merging and reliable large snapshot transfer",
                "[UI] Improved Workout, Active Exercise, and Settings screens",
                "[PRJ] Unified Wear OS and mobile apps into one codebase with shared :core module",
                "[PRJ] Updated to Android 17 (SDK 37.2), AGP 9.5.3, Kotlin 2.5.0, and latest dependencies"
            )
        ),
        ChangelogEntry(
            version = "2.2.0",
            date = "Jun 8, 2026",
            changes = listOf(
                "[NEW] Added QR Code to GitHub repo",
            )
        ),
        ChangelogEntry(
            version = "2.1.3",
            date = "Jun 7, 2026",
            changes = listOf(
                "[NEW] Added device ping test",
                "[PRJ] Wear OS 7 support",
                "[PRJ] Dependency updates",
            )
        ),
        ChangelogEntry(
            version = "2.1.2",
            date = "Apr 28, 2026",
            changes = listOf(
                "[BUG] Fix pause button in ActiveExerciseView not pausing the timer",
                "[BUG] Fix not returning to main page on training delete",
                "[UI] Adjusted EdgeButton size in ActiveExerciseView",
                "[UI] Adjusted spacing and line height in about section",
                "[UI] Improved UI for RepInputDialog",
                "[PRJ] Updated AGP to v9.2.0",
                "[PRJ] Dependency updates",
            )
        ),
        ChangelogEntry(
            version = "2.1.1",
            date = "Apr 7, 2026",
            changes = listOf(
                "[NEW] Added history lookup for workout sessions",
                "[NEW] Added info description for synchronization dialog",
                "[PRJ] Updated AGP to v9.1.0",
                "[PRJ] Dependency updates",
                "[PRJ] Gradle build config update to match Google's AGP 9.x version",
            )
        ),
        ChangelogEntry(
            version = "2.1.0",
            date = "Mar 13, 2026",
            changes = listOf(
                "[NEW] New app logo",
                "[PRJ] Updated several dependencies",
            )
        ),
        ChangelogEntry(
            version = "2.0.2",
            date = "Feb 7, 2026",
            changes = listOf(
                "[NEW] Added session count to device sync page",
                "[NEW] Added confirmation dialog when stopping an active exercise",
                "[UX] Updated Active Exercise Screen with better user experience"
            )
        ),
        ChangelogEntry(
            version = "2.0.1",
            date = "Feb 4, 2026",
            changes = listOf(
                "[FIX] Replaced static translations on device sync page",
                "[FIX] Fixed text alignment in exercise statistics when having insufficient data"
            )
        ),
        ChangelogEntry(
            version = "2.0.0",
            date = "Feb 2, 2026",
            changes = listOf(
                "[NEW] New exercise view with detailed info",
                "[NEW] Added support for editing workouts on wearable devices",
                "[NEW] Added active exercise tracking to track your progress",
                "[UX] Improved syncing with mobile app",
                "[UI] Redesigned user interface for better usability",
                "[PRJ] New branding",
                "[BUG] Bug fixes and performance improvements",
            )
        ),
    )

    val latestVersion: String
        get() = entries.firstOrNull()?.version ?: "Unknown"

    val latestChanges: List<String>
        get() = entries.firstOrNull()?.changes ?: emptyList()
}
