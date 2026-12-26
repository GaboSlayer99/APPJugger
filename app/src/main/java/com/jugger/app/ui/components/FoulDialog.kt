package com.jugger.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.FoulRulesHelper
import com.jugger.app.ui.theme.JuggerColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FoulDialog(
    match: MatchEntity,
    players: List<MatchPlayerEntity>,
    existingFouls: List<MatchFoulEntity>,
    currentHalf: Int,
    currentStone: Int,
    editingFoul: MatchFoulEntity? = null,
    onDismiss: () -> Unit,
    onConfirmNew: (
        severity: String,
        teamSide: String,
        playerName: String,
        playerNumber: String,
        playerRole: String,
        gamePhase: String,
        refereeRole: String,
        refereeName: String,
        summary: String,
        actionTaken: String,
        hasVideo: Boolean,
        hasPhoto: Boolean,
        witnesses: String,
        observations: String,
        sentToCommittee: Boolean,
        pauseMatch: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onConfirmEdit: (MatchFoulEntity) -> Unit = {},
    onDeleteFoul: ((MatchFoulEntity) -> Unit)? = null
) {
    val isEditing = editingFoul != null

    var severity by remember { mutableStateOf(editingFoul?.severity ?: FoulSeverity.WARNING) }
    var teamSide by remember { mutableStateOf(editingFoul?.teamSide ?: TeamSide.A) }
    var playerName by remember { mutableStateOf(editingFoul?.playerName ?: "") }
    var playerNumber by remember { mutableStateOf(editingFoul?.playerNumber ?: "") }
    var playerRole by remember { mutableStateOf(editingFoul?.playerRole ?: "") }
    var gamePhase by remember { mutableStateOf(editingFoul?.gamePhase ?: "") }
    var refereeRole by remember { mutableStateOf(editingFoul?.refereeRole ?: "AC") }
    var refereeName by remember { mutableStateOf(editingFoul?.refereeName ?: "") }
    var summary by remember { mutableStateOf(editingFoul?.summary ?: "") }
    var actionTaken by remember {
        mutableStateOf(editingFoul?.actionTaken ?: FoulRulesHelper.defaultActionFor(FoulSeverity.WARNING))
    }
    var hasVideo by remember { mutableStateOf(editingFoul?.hasVideo ?: false) }
    var hasPhoto by remember { mutableStateOf(editingFoul?.hasPhoto ?: false) }
    var witnesses by remember { mutableStateOf(editingFoul?.witnesses ?: "") }
    var observations by remember { mutableStateOf(editingFoul?.observations ?: "") }
    var sentToCommittee by remember { mutableStateOf(editingFoul?.sentToCommittee ?: false) }
    var pauseMatch by remember { mutableStateOf(severity == FoulSeverity.SEVERE) }
    var applyAutoEscalation by remember { mutableStateOf(true) }
    var showEvidenceSection by remember {
        mutableStateOf(
            isEditing ||
                (editingFoul?.hasVideo == true) ||
                (editingFoul?.hasPhoto == true) ||
                (editingFoul?.witnesses?.isNotBlank() == true) ||
                (editingFoul?.observations?.isNotBlank() == true)
        )
    }

    val teamPlayers = remember(teamSide, players) {
        players.filter { it.teamSide == teamSide }
    }

    val recidivism = remember(teamSide, playerName, existingFouls) {
        val history = if (editingFoul != null) existingFouls.filter { it.id != editingFoul.id } else existingFouls
        FoulRulesHelper.evaluateRecidivism(teamSide, playerName, history)
    }

    val escalation = remember(severity, recidivism, isEditing) {
        if (isEditing) {
            com.jugger.app.domain.EscalatedFoulResult(severity, false, null)
        } else {
            FoulRulesHelper.resolveEscalatedSeverity(severity, recidivism)
        }
    }

    val effectiveSeverity = if (!isEditing && escalation.wasEscalated && applyAutoEscalation) {
        escalation.effectiveSeverity
    } else {
        severity
    }

    val severities = listOf(
        FoulSeverity.WARNING to JuggerColors.AzulRey,
        FoulSeverity.MINOR to JuggerColors.OroWcag,
        FoulSeverity.MEDIUM to JuggerColors.Carmesi,
        FoulSeverity.SEVERE to JuggerColors.CarmesiProfundo
    )

    val halfLabel = when (editingFoul?.half ?: currentHalf) {
        1 -> "1.ª Mitad"
        2 -> "2.ª Mitad"
        else -> "Prórroga"
    }
    val stoneLabel = editingFoul?.stoneNumber ?: currentStone

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isEditing) "Editar Falta / Evidencias" else "Registrar Falta (Manual 2025)",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$halfLabel • Piedra $stoneLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Severity selector
                Text("1. Nivel de sanción", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    severities.forEach { (sev, color) ->
                        val selected = severity == sev
                        FilterChip(
                            selected = selected,
                            onClick = {
                                severity = sev
                                if (!isEditing) {
                                    actionTaken = FoulRulesHelper.defaultActionFor(sev)
                                    sentToCommittee = sev == FoulSeverity.SEVERE
                                    pauseMatch = sev == FoulSeverity.SEVERE
                                }
                            },
                            label = {
                                Text(
                                    FoulRulesHelper.severityShortLabel(sev),
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // 2. Team & Player selector
                Text("2. Equipo y jugador implicado", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = teamSide == TeamSide.A,
                        onClick = {
                            if (teamSide != TeamSide.A) {
                                teamSide = TeamSide.A
                                if (!isEditing) {
                                    playerName = ""
                                    playerNumber = ""
                                    playerRole = ""
                                }
                            }
                        },
                        label = { Text(match.teamAName, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = teamSide == TeamSide.B,
                        onClick = {
                            if (teamSide != TeamSide.B) {
                                teamSide = TeamSide.B
                                if (!isEditing) {
                                    playerName = ""
                                    playerNumber = ""
                                    playerRole = ""
                                }
                            }
                        },
                        label = { Text(match.teamBName, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (teamPlayers.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        teamPlayers.forEach { p ->
                            val numPrefix = if (p.playerNumber.isNotBlank()) "#${p.playerNumber} " else ""
                            val pRecidivism = FoulRulesHelper.evaluateRecidivism(teamSide, p.playerName, existingFouls)
                            val badge = FoulRulesHelper.compactBadgeFor(pRecidivism)
                            val badgeSuffix = if (badge.isNotBlank()) " ($badge)" else ""
                            FilterChip(
                                selected = playerName.equals(p.playerName, ignoreCase = true),
                                onClick = {
                                    playerName = p.playerName
                                    playerNumber = p.playerNumber
                                    playerRole = p.playerRole
                                    applyAutoEscalation = true
                                },
                                label = { Text("$numPrefix${p.playerName}$badgeSuffix") }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = playerName,
                    onValueChange = { playerName = it },
                    label = { Text("Nombre del jugador / entrenador *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = playerNumber,
                        onValueChange = { playerNumber = it },
                        label = { Text("Número (#)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = playerRole,
                        onValueChange = { playerRole = it },
                        label = { Text("Rol (Qwik, Pompfer...)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f)
                    )
                }

                // Recidivism & Automatic Escalation Banner
                if (!isEditing && escalation.wasEscalated) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ESCALAMIENTO AUTOMÁTICO: ${FoulRulesHelper.severityShortLabel(severity).uppercase()} → ${FoulRulesHelper.severityShortLabel(escalation.effectiveSeverity).uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            escalation.escalationReason?.let { reasonText ->
                                Text(
                                    text = reasonText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            Text(
                                text = "Sanción aplicada: ${FoulRulesHelper.defaultActionFor(escalation.effectiveSeverity)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = applyAutoEscalation,
                                    onCheckedChange = { applyAutoEscalation = it }
                                )
                                Text(
                                    text = "Aplicar escalamiento automático (recomendado)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                } else {
                    recidivism.suggestedEscalation?.let { warningText ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            )
                        ) {
                            Text(
                                text = "Reincidencia: $warningText",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // 3. Quick reason chips + summary
                Text("3. Motivo / Resumen *", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FoulRulesHelper.quickReasonsFor(severity).forEach { reason ->
                        FilterChip(
                            selected = summary == reason,
                            onClick = { summary = reason },
                            label = { Text(reason, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Descripción breve (1–2 renglones) *") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = actionTaken,
                    onValueChange = { actionTaken = it },
                    label = { Text("Acción tomada en cancha") },
                    minLines = 1,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // 4. Referee & Phase
                Text("4. Árbitro que reporta y fase", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FoulRulesHelper.refereeRoles.forEach { role ->
                        val zoneColor = JuggerColors.refereeRoleColor(role)
                        val isLightZone = role == "AM1" || role == "APP"
                        FilterChip(
                            selected = refereeRole == role,
                            onClick = { refereeRole = role },
                            label = {
                                Text(
                                    role,
                                    fontWeight = if (refereeRole == role) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = zoneColor,
                                selectedLabelColor = if (isLightZone) JuggerColors.TextoClaro else Color.White
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = refereeName,
                    onValueChange = { refereeName = it },
                    label = { Text("Nombre del árbitro (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FoulRulesHelper.gamePhases.forEach { phase ->
                        FilterChip(
                            selected = gamePhase == phase,
                            onClick = { gamePhase = if (gamePhase == phase) "" else phase },
                            label = { Text(phase, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                if (!isEditing && (effectiveSeverity == FoulSeverity.MEDIUM || effectiveSeverity == FoulSeverity.SEVERE)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = pauseMatch || effectiveSeverity == FoulSeverity.SEVERE,
                            enabled = effectiveSeverity != FoulSeverity.SEVERE,
                            onCheckedChange = { pauseMatch = it }
                        )
                        Text(
                            text = if (effectiveSeverity == FoulSeverity.SEVERE) {
                                "Detener partido automáticamente (Falta grave)"
                            } else {
                                "Pausar contador de piedras al registrar"
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                // 5. Evidence & Committee (collapsible for speed on field)
                TextButton(
                    onClick = { showEvidenceSection = !showEvidenceSection },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (showEvidenceSection) "Ocultar evidencias y seguimiento ▲"
                        else "Agregar evidencias / testigos / Comité ▼"
                    )
                }

                if (showEvidenceSection) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = hasVideo, onCheckedChange = { hasVideo = it })
                            Text("Video", style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = hasPhoto, onCheckedChange = { hasPhoto = it })
                            Text("Foto", style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    OutlinedTextField(
                        value = witnesses,
                        onValueChange = { witnesses = it },
                        label = { Text("Testigos (nombres)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = observations,
                        onValueChange = { observations = it },
                        label = { Text("Observaciones / Seguimiento") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = sentToCommittee || severity == FoulSeverity.SEVERE,
                            enabled = severity != FoulSeverity.SEVERE,
                            onCheckedChange = { sentToCommittee = it }
                        )
                        Text("Enviar expediente al Comité Disciplinario", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (editingFoul != null && onDeleteFoul != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = { onDeleteFoul(editingFoul) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Eliminar registro de falta", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = playerName.isNotBlank() && summary.isNotBlank(),
                onClick = {
                    if (editingFoul != null) {
                        val newTotal = if (editingFoul.severity == severity) {
                            editingFoul.suspensionRoundsTotal
                        } else {
                            FoulRulesHelper.defaultSuspensionRoundsFor(severity)
                        }
                        val newRemaining = if (editingFoul.severity == severity) {
                            editingFoul.suspensionRoundsRemaining
                        } else {
                            newTotal
                        }
                        onConfirmEdit(
                            editingFoul.copy(
                                severity = severity,
                                teamSide = teamSide,
                                playerName = playerName.trim(),
                                playerNumber = playerNumber.trim(),
                                playerRole = playerRole.trim(),
                                gamePhase = gamePhase.trim(),
                                refereeRole = refereeRole.ifBlank { "AC" },
                                refereeName = refereeName.trim(),
                                summary = summary.trim(),
                                actionTaken = actionTaken.ifBlank { FoulRulesHelper.defaultActionFor(severity) }.trim(),
                                hasVideo = hasVideo,
                                hasPhoto = hasPhoto,
                                witnesses = witnesses.trim(),
                                observations = observations.trim(),
                                sentToCommittee = sentToCommittee || severity == FoulSeverity.SEVERE,
                                suspensionRoundsTotal = newTotal,
                                suspensionRoundsRemaining = newRemaining,
                                isExpelled = severity == FoulSeverity.SEVERE
                            )
                        )
                    } else {
                        val escalatedNow = escalation.wasEscalated && applyAutoEscalation
                        val finalAction = if (escalatedNow) {
                            FoulRulesHelper.defaultActionFor(effectiveSeverity)
                        } else {
                            actionTaken.ifBlank { FoulRulesHelper.defaultActionFor(effectiveSeverity) }
                        }
                        val finalObservations = if (escalatedNow && !escalation.escalationReason.isNullOrBlank()) {
                            listOf(escalation.escalationReason, observations.trim())
                                .filter { it.isNotBlank() }
                                .joinToString(" ")
                        } else {
                            observations
                        }
                        onConfirmNew(
                            effectiveSeverity,
                            teamSide,
                            playerName,
                            playerNumber,
                            playerRole,
                            gamePhase,
                            refereeRole,
                            refereeName,
                            summary,
                            finalAction,
                            hasVideo,
                            hasPhoto,
                            witnesses,
                            finalObservations,
                            sentToCommittee || effectiveSeverity == FoulSeverity.SEVERE,
                            pauseMatch || effectiveSeverity == FoulSeverity.SEVERE
                        )
                    }
                }
            ) {
                val buttonText = when {
                    isEditing -> "Guardar cambios"
                    escalation.wasEscalated && applyAutoEscalation -> when (effectiveSeverity) {
                        FoulSeverity.MINOR -> "Registrar Falta leve"
                        FoulSeverity.MEDIUM -> "Registrar Media (3 rondas)"
                        FoulSeverity.SEVERE -> "Registrar Grave (Expulsión)"
                        else -> "Registrar"
                    }
                    else -> "Registrar"
                }
                Text(buttonText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
