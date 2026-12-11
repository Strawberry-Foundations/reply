package org.strawberryfoundations.reply

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.WorkoutPlan
import org.strawberryfoundations.reply.room.entities.WorkoutPlanItem
import org.strawberryfoundations.reply.room.entities.WorkoutPlanJson
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import org.strawberryfoundations.reply.room.entities.WorkoutSetJson
import org.strawberryfoundations.reply.sync.SyncConflictResolver

class SyncConflictResolverTest {

    @Test
    fun exerciseConflictResolution_newerTimestampWins() {
        val local = Exercise(
            id = 5L,
            name = "Bench",
            group = ExerciseGroup.UPPER_BODY,
            weight = 80.0,
            updatedAt = 2_000L,
            syncId = "sync-1"
        )
        val olderRemote = local.copy(id = 99L, weight = 75.0, updatedAt = 1_500L)
        val newerRemote = local.copy(id = 99L, weight = 85.0, updatedAt = 2_500L)

        assertFalse(SyncConflictResolver.shouldApplyRemoteExercise(local, olderRemote))
        assertTrue(SyncConflictResolver.shouldApplyRemoteExercise(local, newerRemote))

        val merged = SyncConflictResolver.mergeExercise(local, newerRemote)
        assertEquals(5L, merged.id)
        assertEquals("sync-1", merged.syncId)
        assertEquals(85.0, merged.weight ?: 0.0, 0.001)
        assertEquals(2_500L, merged.updatedAt)
    }

    @Test
    fun exerciseTombstone_propagatesDeletion() {
        val local = Exercise(
            id = 3L,
            name = "Row",
            group = ExerciseGroup.LEGS,
            updatedAt = 1_000L,
            syncId = "sync-row"
        )
        val deletedRemote = local.copy(
            id = 12L,
            updatedAt = 2_000L,
            deletedAt = 2_000L
        )

        assertTrue(SyncConflictResolver.shouldApplyRemoteExercise(local, deletedRemote))
        val merged = SyncConflictResolver.mergeExercise(local, deletedRemote)
        assertNotNull(merged.deletedAt)
        assertEquals(2_000L, merged.deletedAt)
        assertEquals(3L, merged.id)
    }

    @Test
    fun sessionAndPlanConflictResolution_remapsExerciseIdAndChecksTimestamps() {
        val localSession = WorkoutSession(
            id = 10L,
            exerciseId = 1L,
            currentWeight = 60.0,
            updatedAt = 1_000L,
            syncId = "sess-1"
        )
        val remoteSession = localSession.copy(
            id = 42L,
            exerciseId = 999L,
            currentWeight = 70.0,
            updatedAt = 3_000L
        )
        assertTrue(SyncConflictResolver.shouldApplyRemoteSession(localSession, remoteSession))
        val mergedSession = SyncConflictResolver.mergeSession(localSession, remoteSession, targetExerciseId = 7L)
        assertEquals(10L, mergedSession.id)
        assertEquals(7L, mergedSession.exerciseId)
        assertEquals(70.0, mergedSession.currentWeight, 0.001)

        val localPlan = WorkoutPlan(id = 1L, name = "Push", updatedAt = 5_000L, syncId = "plan-1")
        val olderPlan = localPlan.copy(name = "Old Push", updatedAt = 4_000L)
        val newerPlan = localPlan.copy(name = "Push v2", updatedAt = 6_000L)
        assertFalse(SyncConflictResolver.shouldApplyRemotePlan(localPlan, olderPlan))
        assertTrue(SyncConflictResolver.shouldApplyRemotePlan(localPlan, newerPlan))
    }

    @Test
    fun jsonHelpers_handleRoundTripAndMalformedInputGracefully() {
        val sets = listOf(WorkoutSet(setNumber = 1, weight = 50.0, reps = 12, rpe = 8))
        val decodedSets = WorkoutSetJson.decode(WorkoutSetJson.encode(sets))
        assertEquals(1, decodedSets.size)
        assertEquals(8, decodedSets.first().rpe)
        assertTrue(WorkoutSetJson.decode("not valid json").isEmpty())

        val items = listOf(WorkoutPlanItem(exerciseSyncId = "ex-1", exerciseId = 2L, targetSets = 4, targetReps = 8))
        val decodedItems = WorkoutPlanJson.decode(WorkoutPlanJson.encode(items))
        assertEquals(1, decodedItems.size)
        assertEquals("ex-1", decodedItems.first().exerciseSyncId)
        assertTrue(WorkoutPlanJson.decode("{broken").isEmpty())
    }
}
