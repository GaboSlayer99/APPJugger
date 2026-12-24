package com.jugger.app.domain

import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MatchStatsCalculatorTest {

    @Test
    fun calculatesStonesSinceLastPointAcrossHalves() {
        val events = mutableListOf<PointEventEntity>()

        // First point in half 1 at stone 14 -> 14 stones
        val s1 = MatchStatsCalculator.calculateStonesSinceLastPoint(1, 14, events)
        assertEquals(14, s1)
        events.add(PointEventEntity(matchId = 1, teamSide = TeamSide.A, half = 1, stoneNumber = 14, stonesSinceLastPoint = s1, teamAScoreAfter = 1, teamBScoreAfter = 0))

        // Second point in half 1 at stone 30 -> 16 stones
        val s2 = MatchStatsCalculator.calculateStonesSinceLastPoint(1, 30, events)
        assertEquals(16, s2)
        events.add(PointEventEntity(matchId = 1, teamSide = TeamSide.B, half = 1, stoneNumber = 30, stonesSinceLastPoint = s2, teamAScoreAfter = 1, teamBScoreAfter = 1))

        // First point in half 2 at stone 9 -> 9 stones (reset at start of half 2)
        val s3 = MatchStatsCalculator.calculateStonesSinceLastPoint(2, 9, events)
        assertEquals(9, s3)
    }

    @Test
    fun calculatesAverageStonesPerPointPerTeam() {
        val events = listOf(
            PointEventEntity(matchId = 1, teamSide = TeamSide.A, half = 1, stoneNumber = 10, stonesSinceLastPoint = 10, teamAScoreAfter = 1, teamBScoreAfter = 0),
            PointEventEntity(matchId = 1, teamSide = TeamSide.A, half = 1, stoneNumber = 30, stonesSinceLastPoint = 20, teamAScoreAfter = 2, teamBScoreAfter = 0),
            PointEventEntity(matchId = 1, teamSide = TeamSide.B, half = 1, stoneNumber = 42, stonesSinceLastPoint = 12, teamAScoreAfter = 2, teamBScoreAfter = 1)
        )

        val stats = MatchStatsCalculator.calculate(events)
        assertEquals(3, stats.totalPoints)
        assertEquals(2, stats.teamAPoints)
        assertEquals(1, stats.teamBPoints)
        assertEquals(15.0, stats.teamAAvgStonesPerPoint!!, 0.001)
        assertEquals(12.0, stats.teamBAvgStonesPerPoint!!, 0.001)
        assertEquals(10, stats.fastestPointStones)
        assertEquals(20, stats.longestPointStones)
    }

    @Test
    fun returnsNullAverageWhenTeamHasZeroPoints() {
        val events = listOf(
            PointEventEntity(matchId = 1, teamSide = TeamSide.A, half = 1, stoneNumber = 18, stonesSinceLastPoint = 18, teamAScoreAfter = 1, teamBScoreAfter = 0)
        )

        val stats = MatchStatsCalculator.calculate(events)
        assertEquals(18.0, stats.teamAAvgStonesPerPoint!!, 0.001)
        assertNull(stats.teamBAvgStonesPerPoint)
    }
}
