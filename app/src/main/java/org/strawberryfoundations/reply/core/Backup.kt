package org.strawberryfoundations.reply.core

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.core.model.UserPreferences
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutPlanJson
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID


@Serializable
data class AppBackup(
    val version: Int = 2,
    val timestamp: String,
    val userPreferences: UserPreferences,
    val appSettings: AppSettings,
    val trainingData: List<Exercise> = emptyList(),
    val workoutSessionData: List<WorkoutSession> = emptyList(),
    val workoutPlanData: List<WorkoutPlan> = emptyList()
)

class BackupManager(private val context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    // Migration map for old German enum values
    private val groupMigrationMap = mapOf(
        "Beine" to "LEGS",
        "Oberkörper" to "UPPER_BODY",
        "Cardio" to "CARDIO",
        "Sonstiges" to "OTHER"
    )

    private val database = AppDatabase.getInstance(context)
    private val trainingDao = database.trainingDao()
    private val workoutSessionDao = database.workoutSessionDao()
    private val workoutPlanDao = database.workoutPlanDao()

    suspend fun createBackup(): AppBackup = withContext(Dispatchers.IO) {
        val userPrefs = getUserDataFlow(context).first()
        val settingsDataStore = SettingsDataStore(context)
        val appSettings = settingsDataStore.settingsFlow.first()
        val trainings = trainingDao.getAllIncludingArchivedOnce()
        val workoutSessions = workoutSessionDao.getAllOnce()
        val workoutPlans = workoutPlanDao.getAllOnce()

        AppBackup(
            timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
            userPreferences = userPrefs,
            appSettings = appSettings,
            trainingData = trainings,
            workoutSessionData = workoutSessions,
            workoutPlanData = workoutPlans
        )
    }

    suspend fun exportBackup(outputStream: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            val backup = createBackup()
            val jsonString = json.encodeToString(backup)
            outputStream.use { it.write(jsonString.toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun exportSessionsCsv(outputStream: OutputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            val exercises = trainingDao.getAllIncludingArchivedOnce()
            val sessions = workoutSessionDao.getAllOnce()
            val csv = buildSessionsCsv(exercises, sessions)
            outputStream.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun importBackup(inputStream: InputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonString = inputStream.use { it.readBytes().decodeToString() }
            val migratedJsonString = migrateBackupJson(jsonString)
            val backup = json.decodeFromString<AppBackup>(migratedJsonString)

            database.withTransaction {
                workoutSessionDao.deleteAll()
                workoutPlanDao.deleteAll()
                trainingDao.deleteAll()

                val exerciseIdMap = mutableMapOf<Long, Long>()
                val syncIdByOldId = mutableMapOf<Long, String>()

                backup.trainingData.forEach { training ->
                    val oldId = training.id
                    val syncId = training.syncId.ifBlank { UUID.randomUUID().toString() }
                    val newId = trainingDao.insert(
                        training.copy(id = 0, syncId = syncId)
                    )
                    exerciseIdMap[oldId] = newId
                    syncIdByOldId[oldId] = syncId
                }

                backup.workoutSessionData.forEach { session ->
                    val newExerciseId = exerciseIdMap[session.exerciseId] ?: return@forEach
                    workoutSessionDao.insert(
                        session.copy(
                            id = 0,
                            exerciseId = newExerciseId,
                            syncId = session.syncId.ifBlank { UUID.randomUUID().toString() }
                        )
                    )
                }

                backup.workoutPlanData.forEach { plan ->
                    val remappedItems = plan.decodedItems().mapNotNull { item ->
                        val newExId = exerciseIdMap[item.exerciseId] ?: return@mapNotNull null
                        val resolvedSyncId = syncIdByOldId[item.exerciseId] ?: item.exerciseSyncId
                        item.copy(exerciseId = newExId, exerciseSyncId = resolvedSyncId)
                    }
                    workoutPlanDao.insert(
                        plan.copy(
                            id = 0,
                            itemsJson = WorkoutPlanJson.encode(remappedItems),
                            syncId = plan.syncId.ifBlank { UUID.randomUUID().toString() }
                        )
                    )
                }
            }

            saveUserData(context, backup.userPreferences)
            SettingsDataStore(context).updateSettings { backup.appSettings }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun importBackupMerge(inputStream: InputStream): Boolean = withContext(Dispatchers.IO) {
        try {
            val jsonString = inputStream.use { it.readBytes().decodeToString() }
            val migratedJsonString = migrateBackupJson(jsonString)
            val backup = json.decodeFromString<AppBackup>(migratedJsonString)

            database.withTransaction {
                val exerciseIdMap = mutableMapOf<Long, Long>()
                val syncIdByOldId = mutableMapOf<Long, String>()

                backup.trainingData.forEach { training ->
                    val oldId = training.id
                    val newSyncId = UUID.randomUUID().toString()
                    val newId = trainingDao.insert(
                        training.copy(id = 0, syncId = newSyncId)
                    )
                    exerciseIdMap[oldId] = newId
                    syncIdByOldId[oldId] = newSyncId
                }

                backup.workoutSessionData.forEach { session ->
                    val newExerciseId = exerciseIdMap[session.exerciseId] ?: return@forEach
                    workoutSessionDao.insert(
                        session.copy(
                            id = 0,
                            exerciseId = newExerciseId,
                            syncId = UUID.randomUUID().toString()
                        )
                    )
                }

                backup.workoutPlanData.forEach { plan ->
                    val remappedItems = plan.decodedItems().mapNotNull { item ->
                        val newExId = exerciseIdMap[item.exerciseId] ?: return@mapNotNull null
                        val resolvedSyncId = syncIdByOldId[item.exerciseId] ?: item.exerciseSyncId
                        item.copy(exerciseId = newExId, exerciseSyncId = resolvedSyncId)
                    }
                    workoutPlanDao.insert(
                        plan.copy(
                            id = 0,
                            itemsJson = WorkoutPlanJson.encode(remappedItems),
                            syncId = UUID.randomUUID().toString()
                        )
                    )
                }
            }

            saveUserData(context, backup.userPreferences)
            SettingsDataStore(context).updateSettings { backup.appSettings }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    internal fun migrateBackupJson(jsonString: String): String {
        return try {
            var migratedJson = jsonString

            migratedJson = migratedJson.replace(Regex("\"group\"\\s*:\\s*\"([^\"]+)\"")) { matchResult ->
                val oldValue = matchResult.groupValues[1]
                val newValue = groupMigrationMap[oldValue] ?: oldValue
                "\"group\":\"$newValue\""
            }

            migratedJson = migratedJson.replace(Regex("\"weight\"\\s*:\\s*\"([^\"]+)\"")) {
                val weightAsString = it.groupValues[1].replace(',', '.')
                "\"weight\":${weightAsString.toDoubleOrNull() ?: 0.0}"
            }

            migratedJson
        } catch (e: Exception) {
            e.printStackTrace()
            jsonString
        }
    }

    companion object {
        fun buildSessionsCsv(
            exercises: List<Exercise>,
            sessions: List<WorkoutSession>
        ): String {
            val exerciseById = exercises.associateBy { it.id }
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
            val sb = StringBuilder()
            sb.appendLine(
                "date,exercise,group,type,status,duration_sec,set_number,set_type,weight,unit,reps,est_1rm,rpe,avg_hr,notes"
            )
            for (session in sessions.sortedByDescending { it.startedAt }) {
                val ex = exerciseById[session.exerciseId]
                val dateStr = dateFormat.format(Date(session.startedAt))
                val exName = escapeCsv(ex?.name ?: "Unknown")
                val group = ex?.group?.name ?: "OTHER"
                val type = ex?.exerciseType?.name ?: "WEIGHT_REPS"
                val unit = ex?.weightUnit ?: "kg"
                val notes = escapeCsv(session.notes)
                val avgHr = session.avgHeartRate?.toString() ?: ""

                val sets = session.decodedSets()
                if (sets.isEmpty()) {
                    sb.appendLine(
                        "$dateStr,$exName,$group,$type,${session.status.name},${session.elapsedSeconds},0,,${session.currentWeight},$unit,0,,,$avgHr,$notes"
                    )
                } else {
                    for (set in sets) {
                        val est1Rm = String.format(
                            Locale.US,
                            "%.1f",
                            WorkoutStats.estimateOneRepMax(set.weight, set.reps)
                        )
                        val rpe = set.rpe?.toString() ?: ""
                        sb.appendLine(
                            "$dateStr,$exName,$group,$type,${session.status.name},${session.elapsedSeconds},${set.setNumber},${set.setType.name},${set.weight},$unit,${set.reps},$est1Rm,$rpe,$avgHr,$notes"
                        )
                    }
                }
            }
            return sb.toString()
        }

        private fun escapeCsv(value: String): String {
            val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
            return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
        }
    }
}
