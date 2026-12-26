package com.jugger.app.domain

import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.MatchFoulEntity

data class PlayerRecidivismInfo(
    val warningCount: Int,
    val minorCount: Int,
    val mediumCount: Int,
    val severeCount: Int,
    val suggestedEscalation: String?
)

data class EscalatedFoulResult(
    val effectiveSeverity: String,
    val wasEscalated: Boolean,
    val escalationReason: String?
)

object FoulRulesHelper {

    val refereeRoles: List<String> = listOf("AC", "AS", "AM1", "AM2", "APP")

    val gamePhases: List<String> = listOf("Alineación", "Líneas", "Cuarto de Mal")

    fun severityLabel(severity: String): String = when (severity) {
        FoulSeverity.WARNING -> "Llamado de atención"
        FoulSeverity.MINOR -> "Falta leve"
        FoulSeverity.MEDIUM -> "Falta media"
        FoulSeverity.SEVERE -> "Falta grave"
        else -> severity
    }

    fun severityShortLabel(severity: String): String = when (severity) {
        FoulSeverity.WARNING -> "Llamado"
        FoulSeverity.MINOR -> "Leve"
        FoulSeverity.MEDIUM -> "Media"
        FoulSeverity.SEVERE -> "Grave"
        else -> severity
    }

    fun defaultActionFor(severity: String): String = when (severity) {
        FoulSeverity.WARNING -> "Llamado de atención formal; aviso de escalación a falta leve en reincidencia."
        FoulSeverity.MINOR -> "8 piedras arrodillado."
        FoulSeverity.MEDIUM -> "Suspensión 3 rondas; notificado capitán."
        FoulSeverity.SEVERE -> "Expulsión inmediata del partido; detención total; notificado capitán y apertura de expediente."
        else -> ""
    }

    fun defaultSuspensionRoundsFor(severity: String): Int = when (severity) {
        FoulSeverity.MEDIUM -> 3
        else -> 0
    }

    fun quickReasonsFor(severity: String): List<String> = when (severity) {
        FoulSeverity.WARNING -> listOf(
            "Entrada prematura (0–2 pasos)",
            "Error no malintencionado en conteo de piedras",
            "Comentario aislado sin agresión",
            "Coaching desde banquillo no autorizado"
        )
        FoulSeverity.MINOR -> listOf(
            "Golpe involuntario a la cabeza",
            "Tocar o arrojar el Jugg fuera del campo por descuido",
            "Desplazamiento deliberado del Mal",
            "Coaching no autorizado reiterado",
            "Acumulación de llamados de atención"
        )
        FoulSeverity.MEDIUM -> listOf(
            "Desacato verbal repetido al árbitro",
            "Jugador se niega a arrodillarse tras impacto válido",
            "Uso de equipamiento no homologado",
            "Empuje rudo fuera de zona válida",
            "Reincidencia en faltas leves"
        )
        FoulSeverity.SEVERE -> listOf(
            "Agresión física deliberada",
            "Discriminación o humillación verbal grave",
            "Fingir lesión para manipular resultado",
            "Manipulación del marcador",
            "Participar bajo efectos de sustancias"
        )
        else -> emptyList()
    }

    fun evaluateRecidivism(
        teamSide: String,
        playerName: String,
        existingFouls: List<MatchFoulEntity>
    ): PlayerRecidivismInfo {
        val normalized = playerName.trim().lowercase()
        if (normalized.isEmpty()) {
            return PlayerRecidivismInfo(0, 0, 0, 0, null)
        }
        val playerFouls = existingFouls.filter {
            it.teamSide == teamSide && it.playerName.trim().lowercase() == normalized
        }
        val warnings = playerFouls.count { it.severity == FoulSeverity.WARNING }
        val minors = playerFouls.count { it.severity == FoulSeverity.MINOR }
        val mediums = playerFouls.count { it.severity == FoulSeverity.MEDIUM }
        val severes = playerFouls.count { it.severity == FoulSeverity.SEVERE }

        val suggestion = when {
            severes > 0 -> "Jugador ya expulsado por falta grave."
            mediums > 0 -> "Ya acumula $mediums falta(s) media(s): evaluar sanción agravada o reporte al Comité."
            minors > 0 -> "Ya acumula $minors falta(s) leve(s): la reincidencia puede escalar a Falta media (3 rondas)."
            warnings > 0 -> "Ya acumula $warnings llamado(s) de atención: la repetición implica Falta leve (8 piedras)."
            else -> null
        }

        return PlayerRecidivismInfo(
            warningCount = warnings,
            minorCount = minors,
            mediumCount = mediums,
            severeCount = severes,
            suggestedEscalation = suggestion
        )
    }

    /**
     * Resolves automatic escalation according to the Manual Oficial de Arbitraje 2025:
     * - Repeated WARNING -> escalates to MINOR (8 piedras)
     * - Repeated MINOR (or escalated MINOR) -> escalates to MEDIUM (3 rondas de suspensión)
     * - Repeated MEDIUM (or escalated MEDIUM) -> escalates to SEVERE (expulsión inmediata)
     */
    fun resolveEscalatedSeverity(
        requestedSeverity: String,
        recidivism: PlayerRecidivismInfo
    ): EscalatedFoulResult {
        if (recidivism.severeCount > 0) {
            return EscalatedFoulResult(
                effectiveSeverity = FoulSeverity.SEVERE,
                wasEscalated = requestedSeverity != FoulSeverity.SEVERE,
                escalationReason = if (requestedSeverity != FoulSeverity.SEVERE) {
                    "Jugador ya expulsado previamente por falta grave."
                } else null
            )
        }

        var current = requestedSeverity
        var reason: String? = null

        if (current == FoulSeverity.WARNING && recidivism.warningCount >= 1) {
            current = FoulSeverity.MINOR
            reason = "Escalado automático a Falta leve por reincidencia (${recidivism.warningCount} llamado(s) previo(s))."
        }

        if (current == FoulSeverity.MINOR && recidivism.minorCount >= 1) {
            current = FoulSeverity.MEDIUM
            reason = "Escalado automático a Falta media (suspensión 3 rondas) por acumulación de faltas leves (${recidivism.minorCount} previa(s))."
        }

        if (current == FoulSeverity.MEDIUM && recidivism.mediumCount >= 1) {
            current = FoulSeverity.SEVERE
            reason = "Escalado automático a Falta grave (expulsión inmediata) por reincidencia en faltas medias (${recidivism.mediumCount} previa(s))."
        }

        return EscalatedFoulResult(
            effectiveSeverity = current,
            wasEscalated = current != requestedSeverity,
            escalationReason = reason
        )
    }

    /**
     * Compact badge for player chips in FoulDialog (e.g. "1L", "2A", "1M").
     */
    fun compactBadgeFor(recidivism: PlayerRecidivismInfo): String {
        val parts = buildList {
            if (recidivism.severeCount > 0) add("${recidivism.severeCount}G")
            if (recidivism.mediumCount > 0) add("${recidivism.mediumCount}M")
            if (recidivism.minorCount > 0) add("${recidivism.minorCount}L")
            if (recidivism.warningCount > 0) add("${recidivism.warningCount}A")
        }
        return parts.joinToString("/")
    }

    /**
     * Decrements 1 round from active suspensions when a round ends (point scored).
     */
    fun advanceSuspensionsAfterPoint(fouls: List<MatchFoulEntity>): List<MatchFoulEntity> {
        return fouls
            .filter { it.suspensionRoundsRemaining > 0 }
            .map { it.copy(suspensionRoundsRemaining = (it.suspensionRoundsRemaining - 1).coerceAtLeast(0)) }
    }

    /**
     * Restores 1 round to suspensions that have not yet exceeded their total when a point is annulled.
     */
    fun revertSuspensionsAfterAnnul(fouls: List<MatchFoulEntity>): List<MatchFoulEntity> {
        return fouls
            .filter { it.suspensionRoundsTotal > 0 && it.suspensionRoundsRemaining < it.suspensionRoundsTotal }
            .map { it.copy(suspensionRoundsRemaining = (it.suspensionRoundsRemaining + 1).coerceAtMost(it.suspensionRoundsTotal)) }
    }

    /**
     * Builds the official formal disciplinary notification text from Cap. 8.3 (p. 28)
     * of the Manual Oficial de Arbitraje — Jugger Colombia 2025.
     */
    fun buildFormalNotificationText(foul: MatchFoulEntity, teamName: String): String {
        val numberPart = if (foul.playerNumber.isNotBlank()) " (#${foul.playerNumber})" else ""
        val severityText = severityLabel(foul.severity)
        val preliminaryAction = when (foul.severity) {
            FoulSeverity.MEDIUM -> "$severityText — suspensión ${foul.suspensionRoundsTotal} rondas"
            FoulSeverity.SEVERE -> "$severityText — expulsión inmediata del partido"
            else -> "$severityText — ${foul.actionTaken}"
        }
        return "Por medio de la presente se notifica al jugador ${foul.playerName}$numberPart ($teamName) " +
            "que se abre un proceso disciplinario por ${foul.summary}. " +
            "Acción preliminar aplicada: [$preliminaryAction]. " +
            "Tiene derecho a presentar su versión dentro de 5 días hábiles ante el Comité Disciplinario " +
            "(procesodisciplinario@juggercolombia.co).\n\n" +
            "Comité Arbitral — Jugger Colombia."
    }
}
