package org.strawberryfoundations.reply.core

import android.content.Context
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.core.model.UserPreferences
import org.strawberryfoundations.reply.room.AppDatabase
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID


@Serializable
data class AppBackup(
    val version: Int = 1,
    val timestamp: String,
    val userPreferences: UserPreferences,
    val appSettings: AppSettings,
    val trainingData: List<Exercise> = emptyList(),
    val workoutSessionData: List<WorkoutSession> = emptyList()
)

// BackupManager
class BackupManager(private val context: Context) {
    private val json = Json { 
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }
    
    // Migration map for old german enum values
    private val groupMigrationMap = mapOf(
        "Beine" to "LEGS",
        "Oberkörper" to "UPPER_BODY",
        "Cardio" to "CARDIO",
        "Sonstiges" to "OTHER"
    )
    
    private val database = AppDatabase.getInstance(context)
    private val trainingDao = database.trainingDao()
    private val workoutSessionDao = database.workoutSessionDao()

    // Create a new backup
    suspend fun createBackup(): AppBackup {
        val userPrefs = getUserDataFlow(context).first()
        val settingsDataStore = SettingsDataStore(context)
        val appSettings = settingsDataStore.settingsFlow.first()
        val trainings = trainingDao.getAllIncludingArchivedOnce()
        val workoutSessions = workoutSessionDao.getAllOnce()
        
        return AppBackup(
            timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date()),
            userPreferences = userPrefs,
            appSettings = appSettings,
            trainingData = trainings,
            workoutSessionData = workoutSessions
        )
    }

    // export backup to json
    suspend fun exportBackup(outputStream: OutputStream): Boolean {
        return try {
            val backup = createBackup()
            val jsonString = json.encodeToString(backup)
            outputStream.use { it.write(jsonString.toByteArray()) }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    suspend fun importBackup(inputStream: InputStream): Boolean {
        return try {
            val jsonString = inputStream.use { it.readBytes().decodeToString() }
            val migratedJsonString = migrateBackupJson(jsonString)
            val backup = json.decodeFromString<AppBackup>(migratedJsonString)
            
            saveUserData(context, backup.userPreferences)
            val settingsDataStore = SettingsDataStore(context)
            settingsDataStore.updateSettings { backup.appSettings }
            
            // Delete in correct order (first sessions, then exercises due to FK constraints)
            val currentSessions = workoutSessionDao.getAllOnce()
            currentSessions.forEach { workoutSessionDao.delete(it) }

            val currentTrainings = trainingDao.getAllIncludingArchivedOnce()
            currentTrainings.forEach { trainingDao.delete(it) }

            // Insert exercises and map old IDs to new IDs
            val exerciseIdMap = mutableMapOf<Long, Long>()
            backup.trainingData.forEach { training ->
                val oldId = training.id
                val newId = trainingDao.insert(
                    training.copy(
                        id = 0,
                        syncId = training.syncId.ifBlank { UUID.randomUUID().toString() }
                    )
                )
                exerciseIdMap[oldId] = newId
            }

            // Insert sessions with updated exercise IDs (skip sessions without valid exercise reference)
            backup.workoutSessionData.forEach { session ->
                val newExerciseId = exerciseIdMap[session.exerciseId]
                if (newExerciseId != null) {
                    try {
                        workoutSessionDao.insert(
                            session.copy(
                                id = 0,
                                exerciseId = newExerciseId,
                                syncId = session.syncId.ifBlank { UUID.randomUUID().toString() }
                            )
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    suspend fun importBackupMerge(inputStream: InputStream): Boolean {
        return try {
            val jsonString = inputStream.use { it.readBytes().decodeToString() }
            val migratedJsonString = migrateBackupJson(jsonString)
            val backup = json.decodeFromString<AppBackup>(migratedJsonString)
            
            saveUserData(context, backup.userPreferences)
            val settingsDataStore = SettingsDataStore(context)
            settingsDataStore.updateSettings { backup.appSettings }
            
            // Insert exercises and map old IDs to new IDs
            val exerciseIdMap = mutableMapOf<Long, Long>()
            backup.trainingData.forEach { training ->
                val oldId = training.id
                val newId = trainingDao.insert(
                    training.copy(
                        id = 0,
                        syncId = UUID.randomUUID().toString()
                    )
                )
                exerciseIdMap[oldId] = newId
            }

            // Insert sessions with updated exercise IDs (skip sessions without valid exercise reference)
            backup.workoutSessionData.forEach { session ->
                val newExerciseId = exerciseIdMap[session.exerciseId]
                if (newExerciseId != null) {
                    try {
                        workoutSessionDao.insert(
                            session.copy(
                                id = 0,
                                exerciseId = newExerciseId,
                                syncId = UUID.randomUUID().toString()
                            )
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
            
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
    
    private fun migrateBackupJson(jsonString: String): String {
        try {
            var migratedJson = jsonString
            
            // 1. Migrate group names from German to English
            migratedJson = migratedJson.replace(Regex("\"group\"\\s*:\\s*\"([^\"]+)\"")) { matchResult ->
                val oldValue = matchResult.groupValues[1]
                val newValue = groupMigrationMap[oldValue] ?: oldValue
                "\"group\":\"$newValue\""
            }

            // 2. Migrate "weight" from string to number
            migratedJson = migratedJson.replace(Regex("\"weight\"\\s*:\\s*\"([^\"]+)\"")) {
                val weightAsString = it.groupValues[1].replace(',', '.')
                "\"weight\":${weightAsString.toDoubleOrNull() ?: 0.0}"
            }
            
            return migratedJson
        } catch (e: Exception) {
            e.printStackTrace()
            return jsonString
        }
    }
}
