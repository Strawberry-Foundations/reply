package org.strawberryfoundations.reply.room

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.strawberryfoundations.reply.room.dao.ExerciseDao
import org.strawberryfoundations.reply.room.dao.WorkoutPlanDao
import org.strawberryfoundations.reply.room.dao.WorkoutSessionDao
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutSession


@Database(
    entities = [Exercise::class, WorkoutSession::class, WorkoutPlan::class],
    version = 8
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trainingDao(): ExerciseDao
    abstract fun workoutSessionDao(): WorkoutSessionDao
    abstract fun workoutPlanDao(): WorkoutPlanDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trainings ADD COLUMN color TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS Training")

                db.execSQL("""
                    CREATE TABLE trainings (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        weight REAL,
                        weight_unit TEXT NOT NULL DEFAULT 'kg',
                        note TEXT NOT NULL DEFAULT '',
                        `group` TEXT NOT NULL DEFAULT 'OTHER',
                        color TEXT NOT NULL DEFAULT '',
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER,
                        archived INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())

                db.execSQL("CREATE INDEX index_trainings_name ON trainings(name)")
                db.execSQL("CREATE INDEX index_trainings_group ON trainings(`group`)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trainings ADD COLUMN alt_name TEXT NULL")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE workout_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        exercise_id INTEGER NOT NULL,
                        started_at INTEGER NOT NULL,
                        ended_at INTEGER,
                        status TEXT NOT NULL,
                        current_weight REAL NOT NULL,
                        sets_completed INTEGER NOT NULL DEFAULT 0,
                        total_sets INTEGER,
                        elapsed_seconds INTEGER NOT NULL DEFAULT 0,
                        rest_timer_seconds INTEGER NOT NULL DEFAULT 0,
                        is_resting INTEGER NOT NULL DEFAULT 0,
                        sets_history TEXT NOT NULL DEFAULT '[]',
                        notes TEXT NOT NULL DEFAULT '',
                        updated_at INTEGER NOT NULL,
                        FOREIGN KEY(exercise_id) REFERENCES trainings(id) ON DELETE CASCADE
                    )
                """.trimIndent())

                db.execSQL("CREATE INDEX index_workout_sessions_exercise_id ON workout_sessions(exercise_id)")
                db.execSQL("CREATE INDEX index_workout_sessions_status ON workout_sessions(status)")
                db.execSQL("CREATE INDEX index_workout_sessions_started_at ON workout_sessions(started_at)")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trainings ADD COLUMN sync_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN sync_id TEXT NOT NULL DEFAULT ''")
                db.execSQL("""
                    UPDATE trainings SET sync_id = lower(
                        hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-' ||
                        hex(randomblob(2)) || '-' || hex(randomblob(2)) || '-' ||
                        hex(randomblob(6))
                    ) WHERE sync_id = ''
                """.trimIndent())
                db.execSQL("""
                    UPDATE workout_sessions SET sync_id = lower(
                        hex(randomblob(4)) || '-' || hex(randomblob(2)) || '-' ||
                        hex(randomblob(2)) || '-' || hex(randomblob(2)) || '-' ||
                        hex(randomblob(6))
                    ) WHERE sync_id = ''
                """.trimIndent())
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trainings ADD COLUMN exercise_type TEXT NOT NULL DEFAULT 'WEIGHT_REPS'")
                db.execSQL("ALTER TABLE trainings ADD COLUMN deleted_at INTEGER NULL")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN deleted_at INTEGER NULL")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN plan_id INTEGER NULL")
                db.execSQL("ALTER TABLE workout_sessions ADD COLUMN avg_heart_rate INTEGER NULL")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS workout_plans (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        description TEXT NOT NULL DEFAULT '',
                        color TEXT NOT NULL DEFAULT '',
                        items_json TEXT NOT NULL DEFAULT '[]',
                        created_at INTEGER NOT NULL DEFAULT 0,
                        updated_at INTEGER NOT NULL DEFAULT 0,
                        deleted_at INTEGER NULL,
                        sync_id TEXT NOT NULL DEFAULT ''
                    )
                """.trimIndent())
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java, "training_db"
                )
                    .addMigrations(
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .build().also { INSTANCE = it }
            }
    }
}
