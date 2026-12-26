package com.jugger.app.domain

import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamSide

data class MatchStats(
    val totalPoints: Int,
    val teamAPoints: Int,
    val teamBPoints: Int,
    val teamAAvgStonesPerPoint: Double?,
    val teamBAvgStonesPerPoint: Double?,
    val overallAvgStonesPerPoint: Double?,
    val fastestPointStones: Int?,
    val longestPointStones: Int?,
    val teamAPointsByHalf: Map<Int, Int>,
    val teamBPointsByHalf: Map<Int, Int>
)

data class PointRollbackResult(
    val restoredHalf: Int,
    val restoredStone: Int,
    val restoredTotalStones: Int,
    val stonesRestored: Int
)

object MatchStatsCalculator {

    /**
     * Calculates stones elapsed since the last point in the current half.
     * When a new half begins, stone counting starts from 0, so the first point of that half
     * takes `currentStone` stones.
     */
    fun calculateStonesSinceLastPoint(
        currentHalf: Int,
        currentStone: Int,
        existingEvents: List<PointEventEntity>
    ): Int {
        val lastStoneInHalf = existingEvents
            .lastOrNull { it.half == currentHalf }
            ?.stoneNumber ?: 0
        return (currentStone - lastStoneInHalf).coerceAtLeast(0)
    }

    /**
     * Calculates the exact match stone state to restore when annulling the last point
     * so the play can be restarted from where it began.
     */
    fun calculateStateBeforeLastPoint(
        lastEvent: PointEventEntity,
        currentHalf: Int,
        currentStone: Int,
        totalStonesPlayed: Int
    ): PointRollbackResult {
        val targetHalf = lastEvent.half
        val targetStone = (lastEvent.stoneNumber - lastEvent.stonesSinceLastPoint).coerceAtLeast(0)

        val stonesRolledBack = if (currentHalf == targetHalf) {
            (currentStone - targetStone).coerceAtLeast(0)
        } else {
            (currentStone + (lastEvent.stoneNumber - targetStone)).coerceAtLeast(0)
        }

        val targetTotalStones = (totalStonesPlayed - stonesRolledBack).coerceAtLeast(0)

        return PointRollbackResult(
            restoredHalf = targetHalf,
            restoredStone = targetStone,
            restoredTotalStones = targetTotalStones,
            stonesRestored = stonesRolledBack
        )
    }

    /**
     * Calculates the stone state to restore when repeating the current play (no point scored yet,
     * e.g. due to lack of arbitral consensus or external interference).
     */
    fun calculateStateToRepeatCurrentPlay(
        currentHalf: Int,
        currentStone: Int,
        totalStonesPlayed: Int,
        existingEvents: List<PointEventEntity>
    ): PointRollbackResult {
        val lastStoneInHalf = existingEvents
            .lastOrNull { it.half == currentHalf }
            ?.stoneNumber ?: 0
        val targetStone = lastStoneInHalf.coerceAtMost(currentStone).coerceAtLeast(0)
        val stonesRolledBack = (currentStone - targetStone).coerceAtLeast(0)
        val targetTotalStones = (totalStonesPlayed - stonesRolledBack).coerceAtLeast(0)

        return PointRollbackResult(
            restoredHalf = currentHalf,
            restoredStone = targetStone,
            restoredTotalStones = targetTotalStones,
            stonesRestored = stonesRolledBack
        )
    }

    fun calculate(events: List<PointEventEntity>): MatchStats {
        val teamAEvents = events.filter { it.teamSide == TeamSide.A }
        val teamBEvents = events.filter { it.teamSide == TeamSide.B }

        val teamAAvg = if (teamAEvents.isNotEmpty()) {
            teamAEvents.sumOf { it.stonesSinceLastPoint }.toDouble() / teamAEvents.size
        } else {
            null
        }

        val teamBAvg = if (teamBEvents.isNotEmpty()) {
            teamBEvents.sumOf { it.stonesSinceLastPoint }.toDouble() / teamBEvents.size
        } else {
            null
        }

        val overallAvg = if (events.isNotEmpty()) {
            events.sumOf { it.stonesSinceLastPoint }.toDouble() / events.size
        } else {
            null
        }

        val fastest = events.minOfOrNull { it.stonesSinceLastPoint }
        val longest = events.maxOfOrNull { it.stonesSinceLastPoint }

        val teamAByHalf = teamAEvents.groupingBy { it.half }.eachCount()
        val teamBByHalf = teamBEvents.groupingBy { it.half }.eachCount()

        return MatchStats(
            totalPoints = events.size,
            teamAPoints = teamAEvents.size,
            teamBPoints = teamBEvents.size,
            teamAAvgStonesPerPoint = teamAAvg,
            teamBAvgStonesPerPoint = teamBAvg,
            overallAvgStonesPerPoint = overallAvg,
            fastestPointStones = fastest,
            longestPointStones = longest,
            teamAPointsByHalf = teamAByHalf,
            teamBPointsByHalf = teamBByHalf
        )
    }
}
