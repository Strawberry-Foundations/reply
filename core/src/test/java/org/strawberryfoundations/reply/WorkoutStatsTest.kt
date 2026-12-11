package org.strawberryfoundations.reply

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.strawberryfoundations.reply.core.stats.WeightTrend
import org.strawberryfoundations.reply.core.stats.WorkoutStats
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson
import java.time.LocalDate
import java.time.ZoneId

class WorkoutStatsTest {

    @Test
    fun estimateOneRepMax_epleyFormulaAndEdgeCases() {
        assertEquals(0.0, WorkoutStats.estimateOneRepMax(0.0, 10), 0.001)
        assertEquals(0.0, WorkoutStats.estimateOneRepMax(100.0, 0), 0.001)
        assertEquals(100.0, WorkoutStats.estimateOneRepMax(100.0, 1), 0.001)
        // 100 * (1 + 10/30) = 133.333...
        assertEquals(133.333, WorkoutStats.estimateOneRepMax(100.0, 10), 0.01)
    }

    @Test
    fun detectNewPersonalRecord_ignoresWarmupsAndFirstSessionWithoutHistory() {
        val warmupSet = WorkoutSet(setNumber = 1, weight = 120.0, reps = 10, setType = SetType.WARMUP)
        assertNull(
            WorkoutStats.detectNewPersonalRecord(
                newSet = warmupSet,
                previousCompletedSessions = emptyList()
            )
        )

        val workingSet = WorkoutSet(setNumber = 1, weight = 80.0, reps = 8, setType = SetType.WORKING)
        // Without prior completed sessions or prior sets, should not falsely trigger PR on first ever set
        assertNull(
            WorkoutStats.detectNewPersonalRecord(
                newSet = workingSet,
                previousCompletedSessions = emptyList(),
                currentSessionPreviousSets = emptyList()
            )
        )
    }

    @Test
    fun detectNewPersonalRecord_detectsWeightAnd1RmPr() {
        val previousSession = WorkoutSession(
            id = 1L,
            exerciseId = 10L,
            status = SessionStatus.COMPLETED,
            currentWeight = 80.0,
            setsCompleted = 1,
            setsHistory = WorkoutSetJson.encode(
                listOf(WorkoutSet(setNumber = 1, weight = 80.0, reps = 8))
            )
        )

        val newHeavierSet = WorkoutSet(setNumber = 1, weight = 85.0, reps = 8)
        val hit = WorkoutStats.detectNewPersonalRecord(
            newSet = newHeavierSet,
            previousCompletedSessions = listOf(previousSession)
        )
        assertNotNull(hit)
        assertTrue(hit!!.isMaxWeightPr)
        assertTrue(hit.isEstimated1RmPr)

        // Same weight, more reps -> 1RM PR only
        val moreRepsSet = WorkoutSet(setNumber = 2, weight = 80.0, reps = 12)
        val repHit = WorkoutStats.detectNewPersonalRecord(
            newSet = moreRepsSet,
            previousCompletedSessions = listOf(previousSession)
        )
        assertNotNull(repHit)
        assertFalse(repHit!!.isMaxWeightPr)
        assertTrue(repHit.isEstimated1RmPr)
    }

    @Test
    fun computeExerciseSummary_calculatesStatsAndTrend() {
        val older = WorkoutSession(
            id = 1L,
            exerciseId = 1L,
            startedAt = 1_000_000L,
            status = SessionStatus.COMPLETED,
            currentWeight = 60.0,
            setsCompleted = 2,
            setsHistory = WorkoutSetJson.encode(
                listOf(
                    WorkoutSet(1, 60.0, 10),
                    WorkoutSet(2, 60.0, 10)
                )
            )
        )
        val newer = WorkoutSession(
            id = 2L,
            exerciseId = 1L,
            startedAt = 2_000_000L,
            status = SessionStatus.COMPLETED,
            currentWeight = 65.0,
            setsCompleted = 2,
            setsHistory = WorkoutSetJson.encode(
                listOf(
                    WorkoutSet(1, 65.0, 8),
                    WorkoutSet(2, 65.0, 8)
                )
            )
        )
        val cancelled = WorkoutSession(
            id = 3L,
            exerciseId = 1L,
            startedAt = 3_000_000L,
            status = SessionStatus.CANCELLED,
            currentWeight = 999.0,
            setsCompleted = 0
        )

        val summary = WorkoutStats.computeExerciseSummary(listOf(older, newer, cancelled))
        assertEquals(2, summary.totalSessions)
        assertEquals(4, summary.totalSets)
        assertEquals(65.0, summary.bestWeight, 0.001)
        assertEquals(WeightTrend.UP, summary.weightTrend)
        // Volume = (60*10*2) + (65*8*2) = 1200 + 1040 = 2240
        assertEquals(2240.0, summary.totalVolume, 0.01)
    }

    @Test
    fun computeGlobalDashboardStats_buildsHeatmapStreaksAndPrs() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayMillis = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val yesterdayMillis = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val bench = Exercise(id = 1L, name = "Bench Press", group = ExerciseGroup.UPPER_BODY, weight = 80.0)
        val squat = Exercise(id = 2L, name = "Squat", group = ExerciseGroup.LEGS, weight = 100.0)

        val s1 = WorkoutSession(
            id = 1L,
            exerciseId = 1L,
            startedAt = yesterdayMillis,
            status = SessionStatus.COMPLETED,
            currentWeight = 80.0,
            setsCompleted = 3,
            setsHistory = WorkoutSetJson.encode(listOf(WorkoutSet(1, 80.0, 10)))
        )
        val s2 = WorkoutSession(
            id = 2L,
            exerciseId = 2L,
            startedAt = todayMillis,
            status = SessionStatus.COMPLETED,
            currentWeight = 100.0,
            setsCompleted = 3,
            setsHistory = WorkoutSetJson.encode(listOf(WorkoutSet(1, 100.0, 5)))
        )

        val stats = WorkoutStats.computeGlobalDashboardStats(
            exercises = listOf(bench, squat),
            sessions = listOf(s1, s2),
            weeklyGoal = 4
        )

        assertEquals(2, stats.totalCompletedSessions)
        assertEquals(6, stats.totalSets)
        assertEquals(2, stats.currentDayStreak)
        assertEquals(84, stats.heatmapDays.size)
        assertEquals(2, stats.topPersonalRecords.size)
        assertEquals(1, stats.sessionsByGroup[ExerciseGroup.UPPER_BODY])
        assertEquals(1, stats.sessionsByGroup[ExerciseGroup.LEGS])
    }
}
