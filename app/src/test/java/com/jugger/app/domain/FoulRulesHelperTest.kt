package com.jugger.app.domain

import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.TeamSide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoulRulesHelperTest {

    @Test
    fun evaluatesRecidivismAndSuggestsEscalation() {
        val existing = listOf(
            MatchFoulEntity(
                id = 1,
                matchId = 10,
                severity = FoulSeverity.WARNING,
                teamSide = TeamSide.A,
                playerName = "Juan Pérez",
                half = 1,
                stoneNumber = 12,
                summary = "Entrada prematura",
                actionTaken = FoulRulesHelper.defaultActionFor(FoulSeverity.WARNING)
            )
        )

        val info = FoulRulesHelper.evaluateRecidivism(TeamSide.A, "juan pérez", existing)
        assertEquals(1, info.warningCount)
        assertEquals(0, info.minorCount)
        assertNotNull(info.suggestedEscalation)
        assertTrue(info.suggestedEscalation!!.contains("Falta leve"))

        val clean = FoulRulesHelper.evaluateRecidivism(TeamSide.B, "Otro Jugador", existing)
        assertNull(clean.suggestedEscalation)
    }

    @Test
    fun advancesAndRevertsMediumFoulSuspensions() {
        val foul = MatchFoulEntity(
            id = 2,
            matchId = 10,
            severity = FoulSeverity.MEDIUM,
            teamSide = TeamSide.A,
            playerName = "Juan Pérez",
            half = 1,
            stoneNumber = 67,
            summary = "Desacato verbal",
            actionTaken = FoulRulesHelper.defaultActionFor(FoulSeverity.MEDIUM),
            suspensionRoundsTotal = 3,
            suspensionRoundsRemaining = 3
        )

        val afterPoint1 = FoulRulesHelper.advanceSuspensionsAfterPoint(listOf(foul))
        assertEquals(1, afterPoint1.size)
        assertEquals(2, afterPoint1.first().suspensionRoundsRemaining)

        val reverted = FoulRulesHelper.revertSuspensionsAfterAnnul(afterPoint1)
        assertEquals(1, reverted.size)
        assertEquals(3, reverted.first().suspensionRoundsRemaining)
    }

    @Test
    fun buildsOfficialDisciplinaryNotificationText() {
        val foul = MatchFoulEntity(
            id = 3,
            matchId = 10,
            severity = FoulSeverity.MEDIUM,
            teamSide = TeamSide.A,
            playerName = "Juan Pérez",
            playerNumber = "7",
            half = 1,
            stoneNumber = 67,
            summary = "Desacato verbal repetido",
            actionTaken = FoulRulesHelper.defaultActionFor(FoulSeverity.MEDIUM),
            suspensionRoundsTotal = 3,
            suspensionRoundsRemaining = 3
        )

        val text = FoulRulesHelper.buildFormalNotificationText(foul, "Titans")
        assertTrue(text.contains("Juan Pérez (#7)"))
        assertTrue(text.contains("Titans"))
        assertTrue(text.contains("Desacato verbal repetido"))
        assertTrue(text.contains("procesodisciplinario@juggercolombia.co"))
        assertTrue(text.contains("5 días hábiles"))
    }

    @Test
    fun escalatesAccumulatedWarningsAndMinorFoulsAutomatically() {
        val oneWarning = PlayerRecidivismInfo(1, 0, 0, 0, null)
        val resWarning = FoulRulesHelper.resolveEscalatedSeverity(FoulSeverity.WARNING, oneWarning)
        assertTrue(resWarning.wasEscalated)
        assertEquals(FoulSeverity.MINOR, resWarning.effectiveSeverity)

        val oneMinor = PlayerRecidivismInfo(0, 1, 0, 0, null)
        val resMinor = FoulRulesHelper.resolveEscalatedSeverity(FoulSeverity.MINOR, oneMinor)
        assertTrue(resMinor.wasEscalated)
        assertEquals(FoulSeverity.MEDIUM, resMinor.effectiveSeverity)

        val oneMedium = PlayerRecidivismInfo(0, 0, 1, 0, null)
        val resMedium = FoulRulesHelper.resolveEscalatedSeverity(FoulSeverity.MEDIUM, oneMedium)
        assertTrue(resMedium.wasEscalated)
        assertEquals(FoulSeverity.SEVERE, resMedium.effectiveSeverity)
    }
}
