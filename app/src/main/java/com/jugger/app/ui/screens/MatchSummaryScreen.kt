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
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.ui.JuggerViewModel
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
    var isGenerating by remember { mutableStateOf(false) }

    val activeMatch = match ?: return
    val stats = remember(events) { MatchStatsCalculator.calculate(events) }
    val teamAPlayers = players.filter { it.teamSide == TeamSide.A }
    val teamBPlayers = players.filter { it.teamSide == TeamSide.B }

    val avgAStr = stats.teamAAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"
    val avgBStr = stats.teamBAvgStonesPerPoint?.let { String.format(Locale.US, "%.2f", it) } ?: "N/A"

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Resumen del Partido") },
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Inicio")
                    }
                }
            )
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
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(activeMatch.title, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${activeMatch.teamAName}  ${activeMatch.teamAScore} - ${activeMatch.teamBScore}  ${activeMatch.teamBName}",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Total piedras jugadas: ${activeMatch.totalStonesPlayed}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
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
        }
    }
}
