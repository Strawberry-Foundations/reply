package org.strawberryfoundations.reply

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.ReplyRepository
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.ExerciseType
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DatabaseMigrationAndRepositoryTest {

    @Test
    fun migration7To8PreservesDataAndPassesRoomSchemaValidation() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_7_8_test.db"
        context.deleteDatabase(dbName)
        val dbFile = context.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create a real v7 SQLite database matching exported schema 7.json
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `trainings` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `alt_name` TEXT,
                    `weight` REAL,
                    `weight_unit` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `group` TEXT NOT NULL,
                    `color` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER,
                    `archived` INTEGER NOT NULL,
                    `sync_id` TEXT NOT NULL DEFAULT ''
                )
                """.trimIndent()
            )
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_trainings_name` ON `trainings` (`name`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_trainings_group` ON `trainings` (`group`)")

            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `workout_sessions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `exercise_id` INTEGER NOT NULL,
                    `started_at` INTEGER NOT NULL,
                    `ended_at` INTEGER,
                    `status` TEXT NOT NULL,
                    `current_weight` REAL NOT NULL,
                    `sets_completed` INTEGER NOT NULL,
                    `total_sets` INTEGER,
                    `elapsed_seconds` INTEGER NOT NULL,
                    `rest_timer_seconds` INTEGER NOT NULL,
                    `is_resting` INTEGER NOT NULL,
                    `sets_history` TEXT NOT NULL,
                    `notes` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    `sync_id` TEXT NOT NULL DEFAULT '',
                    FOREIGN KEY(`exercise_id`) REFERENCES `trainings`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_exercise_id` ON `workout_sessions` (`exercise_id`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_status` ON `workout_sessions` (`status`)")
            sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_workout_sessions_started_at` ON `workout_sessions` (`started_at`)")

            sqlite.execSQL(
                """
                INSERT INTO trainings (id, name, alt_name, weight, weight_unit, note, `group`, color, created_at, updated_at, archived, sync_id)
                VALUES (1, 'Squat', 'Back Squat', 100.0, 'kg', 'Depth!', 'LEGS', '#FF5722', 1700000000000, 1700000000000, 0, 'ex-sync-1')
                """.trimIndent()
            )
            sqlite.execSQL(
                """
                INSERT INTO workout_sessions (id, exercise_id, started_at, ended_at, status, current_weight, sets_completed, total_sets, elapsed_seconds, rest_timer_seconds, is_resting, sets_history, notes, updated_at, sync_id)
                VALUES (10, 1, 1700000000000, 1700001800000, 'COMPLETED', 100.0, 3, 3, 1800, 90, 0, '[]', 'Strong', 1700001800000, 'sess-sync-10')
                """.trimIndent()
            )
            sqlite.version = 7
        }

        // Open with Room at v8 using MIGRATION_7_8 — triggers Room's full v8 schema validation
        val roomDb = Room.databaseBuilder(context, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = ReplyRepository(roomDb)

            val migratedExercise = repo.getExerciseById(1L)
            assertNotNull(migratedExercise)
            assertEquals("Squat", migratedExercise!!.name)
            assertEquals(ExerciseType.WEIGHT_REPS, migratedExercise.exerciseType)
            assertNull(migratedExercise.deletedAt)

            val migratedSession = repo.getSessionByIdOnce(10L)
            assertNotNull(migratedSession)
            assertEquals(100.0, migratedSession!!.currentWeight, 0.001)
            assertNull(migratedSession.deletedAt)
            assertNull(migratedSession.planId)
            assertNull(migratedSession.avgHeartRate)

            // Verify new workout_plans table works seamlessly
            val planId = repo.insertPlan(WorkoutPlan(name = "Leg Day"))
            val plans = repo.getAllPlansIncludingDeletedOnce()
            assertEquals(1, plans.size)
            assertEquals(planId, plans.first().id)
            assertEquals("Leg Day", plans.first().name)
        } finally {
            roomDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun purgeOldTombstonesRemovesExpiredDeletesAndPreservesActiveAndRecentTombstones() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val repo = ReplyRepository(db)
            val now = 1_800_000_000_000L
            val expiredDeletedAt = now - TimeUnit.DAYS.toMillis(120)
            val recentDeletedAt = now - TimeUnit.DAYS.toMillis(30)

            val activeExId = db.trainingDao().insert(
                Exercise(name = "Active Bench", group = ExerciseGroup.UPPER_BODY, deletedAt = null)
            )
            val recentDeletedExId = db.trainingDao().insert(
                Exercise(name = "Recent Deleted Row", group = ExerciseGroup.UPPER_BODY, deletedAt = recentDeletedAt)
            )
            val expiredDeletedExId = db.trainingDao().insert(
                Exercise(name = "Expired Deleted Curl", group = ExerciseGroup.UPPER_BODY, deletedAt = expiredDeletedAt)
            )

            db.workoutSessionDao().insert(
                WorkoutSession(exerciseId = activeExId, status = SessionStatus.COMPLETED, currentWeight = 60.0, deletedAt = null)
            )
            db.workoutSessionDao().insert(
                WorkoutSession(exerciseId = activeExId, status = SessionStatus.COMPLETED, currentWeight = 60.0, deletedAt = recentDeletedAt)
            )
            db.workoutSessionDao().insert(
                WorkoutSession(exerciseId = expiredDeletedExId, status = SessionStatus.COMPLETED, currentWeight = 20.0, deletedAt = expiredDeletedAt)
            )

            db.workoutPlanDao().insert(WorkoutPlan(name = "Active PPL", deletedAt = null))
            db.workoutPlanDao().insert(WorkoutPlan(name = "Recent Deleted Plan", deletedAt = recentDeletedAt))
            db.workoutPlanDao().insert(WorkoutPlan(name = "Old Deleted Plan", deletedAt = expiredDeletedAt))

            val result = repo.purgeOldTombstones(retentionDays = 90, nowMillis = now)

            assertEquals(1, result.purgedExercises)
            assertEquals(1, result.purgedSessions)
            assertEquals(1, result.purgedPlans)
            assertEquals(3, result.totalPurged)

            val remainingExercises = repo.getAllExercisesIncludingDeletedOnce()
            assertEquals(2, remainingExercises.size)
            assertNotNull(remainingExercises.firstOrNull { it.id == activeExId })
            assertNotNull(remainingExercises.firstOrNull { it.id == recentDeletedExId })

            assertEquals(2, repo.getAllSessionsIncludingDeletedOnce().size)
            assertEquals(2, repo.getAllPlansIncludingDeletedOnce().size)
        } finally {
            db.close()
        }
    }
}
