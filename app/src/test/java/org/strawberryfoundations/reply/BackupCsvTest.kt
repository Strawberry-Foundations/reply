package org.strawberryfoundations.reply

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.strawberryfoundations.reply.core.BackupManager
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson

class BackupCsvTest {

    @Test
    fun buildSessionsCsv_escapesSpecialCharactersAndAlignsColumns() {
        val exercise = Exercise(
            id = 1L,
            name = "Bench, \"Incline\"",
            group = ExerciseGroup.UPPER_BODY,
            weight = 75.0,
            weightUnit = "kg"
        )
        val sessionWithSets = WorkoutSession(
            id = 1L,
            exerciseId = 1L,
            startedAt = 1_700_000_000_000L,
            status = SessionStatus.COMPLETED,
            currentWeight = 75.0,
            setsCompleted = 1,
            elapsedSeconds = 600L,
            avgHeartRate = 132,
            notes = "Felt strong,\nnext time +2.5kg",
            setsHistory = WorkoutSetJson.encode(
                listOf(WorkoutSet(setNumber = 1, weight = 75.0, reps = 10, setType = SetType.WORKING, rpe = 8))
            )
        )
        val emptySession = WorkoutSession(
            id = 2L,
            exerciseId = 1L,
            startedAt = 1_699_000_000_000L,
            status = SessionStatus.COMPLETED,
            currentWeight = 70.0,
            setsCompleted = 0,
            elapsedSeconds = 120L,
            notes = "Quick test"
        )

        val csv = BackupManager.buildSessionsCsv(
            exercises = listOf(exercise),
            sessions = listOf(sessionWithSets, emptySession)
        )

        val lines = csv.trim().lines()
        assertTrue(lines.first().startsWith("date,exercise,group,type,status,duration_sec"))
        assertEquals(15, lines.first().split(",").size)
        assertTrue(csv.contains("\"Bench, \"\"Incline\"\"\""))
        assertTrue(csv.contains("\"Felt strong,\nnext time +2.5kg\""))
        // Empty-sets row must also have 15 columns (note: exercise name has 1 comma inside quotes, so 16 raw splits -> 15 CSV fields)
        val emptyRow = lines.last()
        assertTrue(emptyRow.endsWith(",Quick test"))
        assertEquals(16, emptyRow.split(",").size)
    }
}
