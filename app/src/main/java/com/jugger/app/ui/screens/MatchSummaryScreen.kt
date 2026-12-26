package com.jugger.app.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.IncidentType
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.FoulRulesHelper
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.ui.JuggerViewModel
import com.jugger.app.ui.components.BrandCard
import com.jugger.app.ui.components.FoulDialog
import com.jugger.app.ui.components.LoveLiveJuggerFooter
import com.jugger.app.ui.components.TricolorSignatureBar
import com.jugger.app.ui.theme.BebasNeueFontFamily
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchSummaryScreen(
    matchId: Long,
    viewModel: JuggerViewModel,
    onBackHome: () -> Unit
) {
    val context = LocalContext.current
    val match by viewModel.observeMatch(matchId).collectAsState(initial = null)
    val players by viewModel.observeMatchPlayers(matchId).collectAsState(initial = emptyList())
    val events by viewModel.observePointEvents(matchId).collectAsState(initial = emptyList())
    val incidents by viewModel.observeMatchIncidents(matchId).collectAsState(initial = emptyList())
    val fouls by viewModel.observeMatchFouls(matchId).collectAsState(initial = emptyList())
    var isGenerating by remember { mutableStateOf(false) }
    var editingFoul by remember { mutableStateOf<MatchFoulEntity?>(null) }

    val activeMatch = match ?: return
    val stats = remember(events) { MatchStatsCalculator.calculate(events) }
    val teamAPlayers = players.filter { it.teamSide == TeamSide.A }
    val teamBPlayers = players.filter { it.teamSide == TeamSide.B }

    val avgAStr = stats.teamAAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"
    val avgBStr = stats.teamBAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"

    Scaffold(
        topBar = {
            Column {
                TricolorSignatureBar()
                TopAppBar(
                    title = { Text("RESUMEN DEL PARTIDO", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onBackHome) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inicio")
                        }
                    }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Final Score Card
            BrandCard(borderColor = MaterialTheme.colorScheme.primary) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(activeMatch.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${activeMatch.teamAName}  ${activeMatch.teamAScore} - ${activeMatch.teamBScore}  ${activeMatch.teamBName}",
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 30.sp,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Total piedras jugadas: ${activeMatch.totalStonesPlayed}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // PDF Button
            Button(
                enabled = !isGenerating,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                onClick = {
                    isGenerating = true
                    viewModel.generateAndSharePdf(matchId) { file, error ->
                        isGenerating = false
                        if (file != null) {
                            val shareIntent = viewModel.buildSharePdfIntent(file)
                            context.startActivity(Intent.createChooser(shareIntent, "Compartir acta PDF"))
                        } else {
                            Toast.makeText(context, error ?: "Error generando PDF", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Text(
                    text = if (isGenerating) " Generando PDF..." else " Generar y Compartir PDF",
                    fontWeight = FontWeight.Bold
                )
            }

            // Statistics Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Estadísticas de Piedras por Punto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Promedio ${activeMatch.teamAName}: $avgAStr piedras / punto")
                    Text("Promedio ${activeMatch.teamBName}: $avgBStr piedras / punto")
                    Text("Punto más rápido: ${stats.fastestPointStones ?: "N/A"} piedras")
                    Text("Punto más largo: ${stats.longestPointStones ?: "N/A"} piedras")
                }
            }

            // Rosters Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Jugadores (Alineaciones Validadas)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeMatch.teamAName, fontWeight = FontWeight.Bold)
                            teamAPlayers.forEach { p ->
                                Text("• ${p.playerName}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeMatch.teamBName, fontWeight = FontWeight.Bold)
                            teamBPlayers.forEach { p ->
                                Text("• ${p.playerName}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Point-by-point Breakdown
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Piedras entre cada Punto", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (events.isEmpty()) {
                        Text("No se anotaron puntos.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        events.forEachIndexed { idx, ev ->
                            val teamName = if (ev.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
                            val halfLabel = if (ev.half <= 2) "M${ev.half}" else "PR"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("#${idx + 1} [$halfLabel] $teamName (${ev.teamAScoreAfter}-${ev.teamBScoreAfter})")
                                Text("${ev.stonesSinceLastPoint} piedras", fontWeight = FontWeight.Bold)
                            }
                            if (idx < events.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // Referee Incident Log (Annulled Points & 20-Stone Reorganization Timeouts)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Registro Arbitral (Anulaciones y Tiempos)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (incidents.isEmpty()) {
                        Text(
                            "No se registraron anulaciones ni tiempos de reorganización.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        incidents.forEachIndexed { idx, inc ->
                            val halfLabel = if (inc.half <= 2) "M${inc.half}" else "PR"
                            val typeLabel = when (inc.type) {
                                IncidentType.POINT_ANNULLED -> "ANULACIÓN"
                                IncidentType.PLAY_REPEATED -> "REPETICIÓN"
                                else -> "20 PIEDRAS"
                            }
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "[$halfLabel • $typeLabel]",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = inc.details,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (idx < incidents.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // Fouls & Disciplinary Sanctions Card (Manual Oficial de Arbitraje 2025 - Cap. 5 & 8)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Faltas y Sanciones Disciplinarias (${fouls.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (fouls.isEmpty()) {
                        Text(
                            "No se registraron llamados ni faltas en este partido.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    } else {
                        val teamAFouls = fouls.filter { it.teamSide == TeamSide.A }
                        val teamBFouls = fouls.filter { it.teamSide == TeamSide.B }
                        Text(
                            text = "${activeMatch.teamAName}: ${teamAFouls.size}  •  ${activeMatch.teamBName}: ${teamBFouls.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        fouls.forEachIndexed { idx, f ->
                            val teamName = if (f.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
                            val halfLabel = if (f.half <= 2) "M${f.half}" else "PR"
                            val numStr = if (f.playerNumber.isNotBlank()) "#${f.playerNumber} " else ""
                            val roleStr = if (f.playerRole.isNotBlank()) " (${f.playerRole})" else ""
                            val refStr = listOf(f.refereeRole, f.refereeName).filter { it.isNotBlank() }.joinToString(" / ")

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "[${FoulRulesHelper.severityLabel(f.severity).uppercase()} • $halfLabel P.${f.stoneNumber}]",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (f.severity == FoulSeverity.MEDIUM || f.severity == FoulSeverity.SEVERE) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    IconButton(onClick = { editingFoul = f }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Editar falta / evidencias")
                                    }
                                }

                                Text(
                                    text = "$numStr${f.playerName}$roleStr — $teamName",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("Motivo: ${f.summary}", style = MaterialTheme.typography.bodySmall)
                                Text("Acción: ${f.actionTaken}", style = MaterialTheme.typography.bodySmall)
                                if (refStr.isNotBlank()) {
                                    Text(
                                        "Reporta: $refStr" + if (f.gamePhase.isNotBlank()) " • Fase: ${f.gamePhase}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }

                                val evidences = buildList {
                                    if (f.hasVideo) add("Video")
                                    if (f.hasPhoto) add("Foto")
                                    if (f.witnesses.isNotBlank()) add("Testigos: ${f.witnesses}")
                                }
                                if (evidences.isNotEmpty()) {
                                    Text(
                                        "Evidencias: ${evidences.joinToString(" • ")}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (f.observations.isNotBlank() || f.sentToCommittee) {
                                    val comm = if (f.sentToCommittee) "Expediente a Comité. " else ""
                                    Text(
                                        "Seguimiento: $comm${f.observations}".trim(),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }

                                if (f.severity == FoulSeverity.MEDIUM || f.severity == FoulSeverity.SEVERE) {
                                    OutlinedButton(
                                        onClick = {
                                            val text = FoulRulesHelper.buildFormalNotificationText(f, teamName)
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Notificación disciplinaria — Jugger Colombia")
                                                putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(shareIntent, "Enviar notificación disciplinaria")
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null)
                                        Text(" Compartir notificación oficial (Cap. 8.3)")
                                    }
                                }
                            }

                            if (idx < fouls.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            LoveLiveJuggerFooter()
        }
    }

    editingFoul?.let { foulToEdit ->
        FoulDialog(
            match = activeMatch,
            players = players,
            existingFouls = fouls,
            currentHalf = foulToEdit.half,
            currentStone = foulToEdit.stoneNumber,
            editingFoul = foulToEdit,
            onDismiss = { editingFoul = null },
            onConfirmEdit = { updated ->
                editingFoul = null
                viewModel.updateFoul(updated)
            },
            onDeleteFoul = { toDelete ->
                editingFoul = null
                viewModel.deleteFoul(toDelete)
            }
        )
    }
}
