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
