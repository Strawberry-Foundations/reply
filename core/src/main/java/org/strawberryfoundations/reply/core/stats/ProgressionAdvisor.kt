package org.strawberryfoundations.reply.core.stats

import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseType
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import kotlin.math.roundToInt

enum class ProgressionReason {
    LOW_RPE_MASTERY,
    HIGH_REP_MASTERY,
    CONSISTENT_COMPLETION
}

data class WeightSuggestion(
    val currentWeight: Double,
    val suggestedWeight: Double,
    val increment: Double,
    val reason: ProgressionReason
)

/**
 * Rule-based progressive overload advisor.
 * Evaluates recent completed working sets (excluding warm-up sets) and suggests
 * the next smallest configured weight increment when the current load is mastered.
 */
object ProgressionAdvisor {

    fun suggestNextWeight(
        exercise: Exercise,
        sessions: List<WorkoutSession>,
        weightSteps: Collection<Double> = listOf(2.5),
        targetReps: Int = 10
    ): WeightSuggestion? {
        if (exercise.exerciseType != ExerciseType.WEIGHT_REPS) return null

        val completed = sessions
            .filter { it.status == SessionStatus.COMPLETED && it.deletedAt == null }
            .sortedByDescending { it.startedAt }

        val latest = completed.firstOrNull() ?: return null
        val baseWeight = exercise.weight?.takeIf { it > 0.0 }
            ?: latest.currentWeight.takeIf { it > 0.0 }
            ?: return null

        val latestWorking = workingSetsOf(latest)
        if (latestWorking.size < 2) return null

        // Only recommend moving up if the latest session was actually performed at or above baseWeight
        val latestTopWeight = maxOf(latest.currentWeight, latestWorking.maxOfOrNull { it.weight } ?: 0.0)
        if (latestTopWeight + 0.01 < baseWeight) return null

        val increment = weightSteps
            .filter { it > 0.0 }
            .minOrNull()
            ?: 2.5

        val suggestedWeight = (((baseWeight + increment) * 100.0).roundToInt()) / 100.0

        // 1. Controlled effort (all working sets rated RPE <= 7 with solid reps)
        val allLowRpe = latestWorking.all { it.rpe != null && it.rpe <= 7 && it.reps >= 8 }
        if (allLowRpe) {
            return WeightSuggestion(
                currentWeight = baseWeight,
                suggestedWeight = suggestedWeight,
                increment = increment,
                reason = ProgressionReason.LOW_RPE_MASTERY
            )
        }

        // 2. Rep target mastery across every working set
        val allHitTargetReps = latestWorking.all { it.reps >= targetReps }
        if (allHitTargetReps) {
            return WeightSuggestion(
                currentWeight = baseWeight,
                suggestedWeight = suggestedWeight,
                increment = increment,
                reason = ProgressionReason.HIGH_REP_MASTERY
            )
        }

        // 3. Consistent completion across the last two sessions at the same weight
        if (completed.size >= 2 && latestWorking.size >= 3 && latestWorking.all { it.reps >= 8 }) {
            val previous = completed[1]
            val previousWorking = workingSetsOf(previous)
            val prevTopWeight = maxOf(previous.currentWeight, previousWorking.maxOfOrNull { it.weight } ?: 0.0)
            if (prevTopWeight + 0.01 >= baseWeight &&
                previousWorking.size >= 3 &&
                previousWorking.all { it.reps >= 8 }
            ) {
                return WeightSuggestion(
                    currentWeight = baseWeight,
                    suggestedWeight = suggestedWeight,
                    increment = increment,
                    reason = ProgressionReason.CONSISTENT_COMPLETION
                )
            }
        }

        return null
    }

    private fun workingSetsOf(session: WorkoutSession): List<WorkoutSet> =
        session.decodedSets().filter { it.setType != SetType.WARMUP && it.reps > 0 }
}
