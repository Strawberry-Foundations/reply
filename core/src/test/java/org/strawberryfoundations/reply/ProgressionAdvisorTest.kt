package org.strawberryfoundations.reply

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.strawberryfoundations.reply.core.stats.ProgressionAdvisor
import org.strawberryfoundations.reply.core.stats.ProgressionReason
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseType
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson

class ProgressionAdvisorTest {

    private fun benchPress(weight: Double = 80.0, type: ExerciseType = ExerciseType.WEIGHT_REPS) = Exercise(
        id = 1L,
        name = "Bench Press",
        weight = weight,
        exerciseType = type
    )

    private fun completedSession(
        startedAt: Long,
        weight: Double,
        sets: List<WorkoutSet>
    ) = WorkoutSession(
        id = startedAt,
        exerciseId = 1L,
        startedAt = startedAt,
        endedAt = startedAt + 1_800_000L,
        status = SessionStatus.COMPLETED,
        currentWeight = weight,
        setsCompleted = sets.size,
        setsHistory = WorkoutSetJson.encode(sets),
        updatedAt = startedAt + 1_800_000L
    )

    @Test
    fun suggestsIncrementWhenAllWorkingSetsHaveLowRpe() {
        val sets = listOf(
            WorkoutSet(1, reps = 12, weight = 40.0, setType = SetType.WARMUP, rpe = 4),
            WorkoutSet(2, reps = 8, weight = 80.0, setType = SetType.WORKING, rpe = 7),
            WorkoutSet(3, reps = 8, weight = 80.0, setType = SetType.WORKING, rpe = 7),
            WorkoutSet(4, reps = 9, weight = 80.0, setType = SetType.WORKING, rpe = 6)
        )
        val suggestion = ProgressionAdvisor.suggestNextWeight(
            exercise = benchPress(80.0),
            sessions = listOf(completedSession(1_000L, 80.0, sets)),
            weightSteps = listOf(2.5, 5.0, 10.0)
        )

        assertNotNull(suggestion)
        assertEquals(80.0, suggestion!!.currentWeight, 0.001)
        assertEquals(82.5, suggestion.suggestedWeight, 0.001)
        assertEquals(2.5, suggestion.increment, 0.001)
        assertEquals(ProgressionReason.LOW_RPE_MASTERY, suggestion.reason)
    }

    @Test
    fun suggestsIncrementWhenAllWorkingSetsHitRepTarget() {
        val sets = listOf(
            WorkoutSet(1, reps = 10, weight = 80.0, setType = SetType.WORKING, rpe = 9),
            WorkoutSet(2, reps = 11, weight = 80.0, setType = SetType.WORKING, rpe = 9),
            WorkoutSet(3, reps = 10, weight = 80.0, setType = SetType.WORKING, rpe = 10)
        )
        val suggestion = ProgressionAdvisor.suggestNextWeight(
            exercise = benchPress(80.0),
            sessions = listOf(completedSession(1_000L, 80.0, sets)),
            weightSteps = listOf(1.25, 2.5, 5.0),
            targetReps = 10
        )

        assertNotNull(suggestion)
        assertEquals(81.25, suggestion!!.suggestedWeight, 0.001)
        assertEquals(1.25, suggestion.increment, 0.001)
        assertEquals(ProgressionReason.HIGH_REP_MASTERY, suggestion.reason)
    }

    @Test
    fun suggestsIncrementAfterTwoConsistentSessionsAtSameWeight() {
        val workingSets = listOf(
            WorkoutSet(1, reps = 8, weight = 80.0, setType = SetType.WORKING, rpe = 8),
            WorkoutSet(2, reps = 8, weight = 80.0, setType = SetType.WORKING, rpe = 8),
            WorkoutSet(3, reps = 8, weight = 80.0, setType = SetType.WORKING, rpe = 9)
        )
        val sessions = listOf(
            completedSession(2_000L, 80.0, workingSets),
            completedSession(1_000L, 80.0, workingSets)
        )
        val suggestion = ProgressionAdvisor.suggestNextWeight(
            exercise = benchPress(80.0),
            sessions = sessions,
            weightSteps = listOf(2.5, 5.0)
        )

        assertNotNull(suggestion)
        assertEquals(82.5, suggestion!!.suggestedWeight, 0.001)
        assertEquals(ProgressionReason.CONSISTENT_COMPLETION, suggestion.reason)
    }

    @Test
    fun returnsNullWhenOnlyWarmupSetsOrBodyweightExercise() {
        val warmupsOnly = listOf(
            WorkoutSet(1, reps = 15, weight = 40.0, setType = SetType.WARMUP, rpe = 3),
            WorkoutSet(2, reps = 15, weight = 40.0, setType = SetType.WARMUP, rpe = 3)
        )
        assertNull(
            ProgressionAdvisor.suggestNextWeight(
                exercise = benchPress(80.0),
                sessions = listOf(completedSession(1_000L, 80.0, warmupsOnly)),
                weightSteps = listOf(2.5)
            )
        )

        val bodyweightSets = listOf(
            WorkoutSet(1, reps = 12, weight = 0.0, setType = SetType.WORKING, rpe = 6),
            WorkoutSet(2, reps = 12, weight = 0.0, setType = SetType.WORKING, rpe = 6)
        )
        assertNull(
            ProgressionAdvisor.suggestNextWeight(
                exercise = benchPress(0.0, type = ExerciseType.BODYWEIGHT_REPS),
                sessions = listOf(completedSession(1_000L, 0.0, bodyweightSets)),
                weightSteps = listOf(2.5)
            )
        )
    }

    @Test
    fun returnsNullWhenSingleHardSessionBelowTargetReps() {
        val hardSets = listOf(
            WorkoutSet(1, reps = 6, weight = 80.0, setType = SetType.WORKING, rpe = 9),
            WorkoutSet(2, reps = 6, weight = 80.0, setType = SetType.WORKING, rpe = 9),
            WorkoutSet(3, reps = 5, weight = 80.0, setType = SetType.WORKING, rpe = 10)
        )
        val suggestion = ProgressionAdvisor.suggestNextWeight(
            exercise = benchPress(80.0),
            sessions = listOf(completedSession(1_000L, 80.0, hardSets)),
            weightSteps = listOf(2.5)
        )
        assertNull(suggestion)
    }
}
