package org.strawberryfoundations.reply.core.stats

import org.strawberryfoundations.reply.room.entities.Exercise
import org.strawberryfoundations.reply.room.entities.ExerciseGroup
import org.strawberryfoundations.reply.room.entities.SessionStatus
import org.strawberryfoundations.reply.room.entities.SetType
import org.strawberryfoundations.reply.room.entities.WorkoutSession
import org.strawberryfoundations.reply.room.entities.WorkoutSet
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

enum class WeightTrend {
    UP,
    DOWN,
    FLAT
}

data class PrHit(
    val isMaxWeightPr: Boolean,
    val isEstimated1RmPr: Boolean,
    val estimated1Rm: Double
) {
    val isAnyPr: Boolean get() = isMaxWeightPr || isEstimated1RmPr
}

data class ExerciseSummary(
    val completedSessions: List<WorkoutSession>,
    val bestWeight: Double,
    val bestEstimated1Rm: Double,
    val avgWeight: Double,
    val totalSets: Int,
    val totalVolume: Double,
    val totalSessions: Int,
    val lastSession: WorkoutSession?,
    val lastSessionSets: List<WorkoutSet>,
    val weightTrend: WeightTrend
)

data class HeatmapDay(
    val date: LocalDate,
    val sessionCount: Int
)

data class ExercisePrRecord(
    val exercise: Exercise,
    val maxWeight: Double,
    val estimated1Rm: Double,
    val achievedAt: Long
)

data class GlobalDashboardStats(
    val totalCompletedSessions: Int,
    val totalSets: Int,
    val totalVolume: Double,
    val sessionsThisWeek: Int,
    val weeklyGoal: Int,
    val currentWeekStreak: Int,
    val currentDayStreak: Int,
    val volumeByGroup: Map<ExerciseGroup, Double>,
    val sessionsByGroup: Map<ExerciseGroup, Int>,
    val heatmapDays: List<HeatmapDay>,
    val topPersonalRecords: List<ExercisePrRecord>
)

object WorkoutStats {

    /**
     * Epley formula for estimated 1-Rep Max.
     * Warm-up sets or non-positive weight/reps return 0.
     */
    fun estimateOneRepMax(weight: Double, reps: Int): Double {
        if (weight <= 0.0 || reps <= 0) return 0.0
        if (reps == 1) return weight
        return weight * (1.0 + reps / 30.0)
    }

    fun sessionVolume(session: WorkoutSession): Double {
        val sets = session.decodedSets()
        return sets.sumOf { set ->
            if (set.weight > 0.0 && set.reps > 0) set.weight * set.reps else 0.0
        }
    }

    fun sessionMaxWeight(session: WorkoutSession): Double {
        val workingSets = session.decodedSets().filter { it.setType != SetType.WARMUP }
        val maxFromSets = workingSets.maxOfOrNull { it.weight }
        return maxOf(maxFromSets ?: 0.0, session.currentWeight)
    }

    fun sessionBest1Rm(session: WorkoutSession): Double {
        val workingSets = session.decodedSets().filter { it.setType != SetType.WARMUP }
        return workingSets.maxOfOrNull { estimateOneRepMax(it.weight, it.reps) } ?: 0.0
    }

    fun computeExerciseSummary(sessions: List<WorkoutSession>): ExerciseSummary {
        val completed = sessions
            .filter { it.status == SessionStatus.COMPLETED && it.deletedAt == null }
            .sortedByDescending { it.startedAt }

        if (completed.isEmpty()) {
            return ExerciseSummary(
                completedSessions = emptyList(),
                bestWeight = 0.0,
                bestEstimated1Rm = 0.0,
                avgWeight = 0.0,
                totalSets = 0,
                totalVolume = 0.0,
                totalSessions = 0,
                lastSession = null,
                lastSessionSets = emptyList(),
                weightTrend = WeightTrend.FLAT
            )
        }

        val bestWeight = completed.maxOf { sessionMaxWeight(it) }
        val best1Rm = completed.maxOf { sessionBest1Rm(it) }
        val avgWeight = completed.map { it.currentWeight }.average()
        val totalSets = completed.sumOf { it.setsCompleted }
        val totalVolume = completed.sumOf { sessionVolume(it) }
        val lastSession = completed.first()
        val lastSessionSets = lastSession.decodedSets()

        val trend = if (completed.size >= 2) {
            val latest = completed[0].currentWeight
            val prev = completed[1].currentWeight
            when {
                latest > prev + 0.01 -> WeightTrend.UP
                latest < prev - 0.01 -> WeightTrend.DOWN
                else -> WeightTrend.FLAT
            }
        } else {
            WeightTrend.FLAT
        }

        return ExerciseSummary(
            completedSessions = completed,
            bestWeight = bestWeight,
            bestEstimated1Rm = best1Rm,
            avgWeight = avgWeight,
            totalSets = totalSets,
            totalVolume = totalVolume,
            totalSessions = completed.size,
            lastSession = lastSession,
            lastSessionSets = lastSessionSets,
            weightTrend = trend
        )
    }

    fun detectNewPersonalRecord(
        newSet: WorkoutSet,
        previousCompletedSessions: List<WorkoutSession>,
        currentSessionPreviousSets: List<WorkoutSet> = emptyList()
    ): PrHit? {
        if (newSet.setType == SetType.WARMUP || newSet.weight <= 0.0 || newSet.reps <= 0) {
            return null
        }

        val priorSets = previousCompletedSessions
            .filter { it.status == SessionStatus.COMPLETED && it.deletedAt == null }
            .flatMap { it.decodedSets() }
            .filter { it.setType != SetType.WARMUP } +
            currentSessionPreviousSets.filter { it.setType != SetType.WARMUP }

        // Need at least one previous completed session so the very first set ever isn't noisy
        if (previousCompletedSessions.none { it.status == SessionStatus.COMPLETED && it.deletedAt == null }) {
            return null
        }

        val priorMaxWeight = priorSets.maxOfOrNull { it.weight } ?: 0.0
        val priorMax1Rm = priorSets.maxOfOrNull { estimateOneRepMax(it.weight, it.reps) } ?: 0.0

        val new1Rm = estimateOneRepMax(newSet.weight, newSet.reps)
        val isWeightPr = newSet.weight > priorMaxWeight + 0.01
        val is1RmPr = new1Rm > priorMax1Rm + 0.25

        return if (isWeightPr || is1RmPr) {
            PrHit(
                isMaxWeightPr = isWeightPr,
                isEstimated1RmPr = is1RmPr,
                estimated1Rm = new1Rm
            )
        } else {
            null
        }
    }

    fun computeGlobalDashboardStats(
        exercises: List<Exercise>,
        sessions: List<WorkoutSession>,
        weeklyGoal: Int = 3,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): GlobalDashboardStats {
        val exerciseById = exercises.associateBy { it.id }
        val completed = sessions.filter { it.status == SessionStatus.COMPLETED && it.deletedAt == null }

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

        val sessionDates = completed.map {
            Instant.ofEpochMilli(it.startedAt).atZone(zoneId).toLocalDate()
        }
        val countByDate = sessionDates.groupingBy { it }.eachCount()

        val sessionsThisWeek = sessionDates.count { !it.isBefore(weekStart) && !it.isAfter(today) }

        // Current consecutive day streak (counting from today or yesterday if not trained yet today)
        var dayStreak = 0
        var cursorDay = if ((countByDate[today] ?: 0) > 0) today else today.minusDays(1)
        while ((countByDate[cursorDay] ?: 0) > 0) {
            dayStreak++
            cursorDay = cursorDay.minusDays(1)
        }

        // Current consecutive week streak meeting weeklyGoal
        val countByWeekStart = sessionDates
            .map { it.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .groupingBy { it }
            .eachCount()
        var weekStreak = 0
        var cursorWeek = if ((countByWeekStart[weekStart] ?: 0) >= weeklyGoal) {
            weekStart
        } else {
            weekStart.minusWeeks(1)
        }
        while ((countByWeekStart[cursorWeek] ?: 0) >= weeklyGoal) {
            weekStreak++
            cursorWeek = cursorWeek.minusWeeks(1)
        }

        // Heatmap for last 84 days (12 weeks ending today)
        val heatmapDays = (83 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            HeatmapDay(date = date, sessionCount = countByDate[date] ?: 0)
        }

        // Breakdown by muscle group
        val volumeByGroup = mutableMapOf<ExerciseGroup, Double>()
        val sessionsByGroup = mutableMapOf<ExerciseGroup, Int>()
        ExerciseGroup.entries.forEach {
            volumeByGroup[it] = 0.0
            sessionsByGroup[it] = 0
        }

        var totalSets = 0
        var totalVolume = 0.0
        for (session in completed) {
            totalSets += session.setsCompleted
            val vol = sessionVolume(session)
            totalVolume += vol
            val group = exerciseById[session.exerciseId]?.group ?: ExerciseGroup.OTHER
            volumeByGroup[group] = (volumeByGroup[group] ?: 0.0) + vol
            sessionsByGroup[group] = (sessionsByGroup[group] ?: 0) + 1
        }

        // Top Personal Records per exercise
        val prs = completed
            .groupBy { it.exerciseId }
            .mapNotNull { (exerciseId, exSessions) ->
                val ex = exerciseById[exerciseId] ?: return@mapNotNull null
                if (ex.deletedAt != null || ex.archived) return@mapNotNull null
                var bestWeight = 0.0
                var best1Rm = 0.0
                var achievedAt = 0L
                for (s in exSessions) {
                    val w = sessionMaxWeight(s)
                    val rm = sessionBest1Rm(s)
                    if (rm > best1Rm || (rm == best1Rm && w > bestWeight)) {
                        best1Rm = rm
                        bestWeight = maxOf(bestWeight, w)
                        achievedAt = s.startedAt
                    } else if (w > bestWeight) {
                        bestWeight = w
                        if (achievedAt == 0L) achievedAt = s.startedAt
                    }
                }
                if (bestWeight <= 0.0 && best1Rm <= 0.0) return@mapNotNull null
                ExercisePrRecord(
                    exercise = ex,
                    maxWeight = bestWeight,
                    estimated1Rm = best1Rm,
                    achievedAt = achievedAt
                )
            }
            .sortedByDescending { it.estimated1Rm }
            .take(8)

        return GlobalDashboardStats(
            totalCompletedSessions = completed.size,
            totalSets = totalSets,
            totalVolume = totalVolume,
            sessionsThisWeek = sessionsThisWeek,
            weeklyGoal = weeklyGoal,
            currentWeekStreak = weekStreak,
            currentDayStreak = dayStreak,
            volumeByGroup = volumeByGroup,
            sessionsByGroup = sessionsByGroup,
            heatmapDays = heatmapDays,
            topPersonalRecords = prs
        )
    }
}
