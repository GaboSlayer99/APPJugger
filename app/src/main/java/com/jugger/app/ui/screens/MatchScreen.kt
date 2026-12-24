package com.jugger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.ui.JuggerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchScreen(
    matchId: Long,
    viewModel: JuggerViewModel,
    onMatchFinished: (Long) -> Unit
) {
    val match by viewModel.observeMatch(matchId).collectAsState(initial = null)
    val events by viewModel.observePointEvents(matchId).collectAsState(initial = emptyList())
    val timerState by viewModel.timerState.collectAsState()

    var isLocked by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

    LaunchedEffect(match?.id) {
        match?.let { viewModel.resumeExistingMatchInService(it) }
    }

    val activeMatch = match ?: return

    val currentHalf = if (timerState.matchId == matchId) timerState.currentHalf else activeMatch.currentHalf
    val currentStone = if (timerState.matchId == matchId) timerState.currentStone else activeMatch.currentStone
    val stonesPerHalf = activeMatch.stonesPerHalf
    val isRunning = timerState.matchId == matchId && timerState.isRunning
    val halfCompleted = timerState.matchId == matchId && timerState.halfCompleted

    val halfTitle = when (currentHalf) {
        1 -> "1.ª Mitad"
        2 -> "2.ª Mitad"
        else -> "Prórroga"
    }

    val stonesInCurrentPoint = MatchStatsCalculator.calculateStonesSinceLastPoint(
        currentHalf = currentHalf,
        currentStone = currentStone,
        existingEvents = events
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(activeMatch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(halfTitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                },
                actions = {
                    IconButton(onClick = { isLocked = !isLocked }) {
                        Icon(
                            imageVector = if (isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                            contentDescription = "Bloquear controles"
                        )
                    }
                    IconButton(
                        enabled = !isLocked,
                        onClick = { showFinishDialog = true }
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = "Finalizar partido")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stone Counter Card
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (currentHalf <= 2) "PIEDRAS ($halfTitle)" else "PIEDRAS (PRÓRROGA)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = if (currentHalf <= 2) "$currentStone / $stonesPerHalf" else "$currentStone",
                        fontSize = 54.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (halfCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                    )

                    if (currentHalf <= 2 && stonesPerHalf > 0) {
                        LinearProgressIndicator(
                            progress = { (currentStone.toFloat() / stonesPerHalf.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Piedras en el punto actual: $stonesInCurrentPoint",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !isLocked && currentStone > 0,
                            onClick = { viewModel.adjustStone(-1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-1", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            enabled = !isLocked && !halfCompleted,
                            onClick = {
                                if (isRunning) viewModel.pauseTimer() else viewModel.startTimer()
                            },
                            modifier = Modifier
                                .weight(2f)
                                .height(54.dp)
                        ) {
                            Icon(
                                imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null
                            )
                            Text(
                                text = if (isRunning) " PAUSAR" else " INICIAR",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        OutlinedButton(
                            enabled = !isLocked,
                            onClick = { viewModel.adjustStone(1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+1", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (halfCompleted || currentHalf < 2) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(
                            enabled = !isLocked,
                            onClick = { viewModel.nextHalf() }
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = null)
                            Text(
                                text = when (currentHalf) {
                                    1 -> " Pasar a 2.ª Mitad"
                                    2 -> " Iniciar Prórroga"
                                    else -> " Reiniciar Prórroga"
                                }
                            )
                        }
                    }
                }
            }

            // Scoreboard for 2 Teams
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TeamScoreCard(
                    teamName = activeMatch.teamAName,
                    score = activeMatch.teamAScore,
                    colorHex = activeMatch.teamAColorHex,
                    enabled = !isLocked,
                    onScore = { viewModel.recordPoint(matchId, TeamSide.A) },
                    modifier = Modifier.weight(1f)
                )
                TeamScoreCard(
                    teamName = activeMatch.teamBName,
                    score = activeMatch.teamBScore,
                    colorHex = activeMatch.teamBColorHex,
                    enabled = !isLocked,
                    onScore = { viewModel.recordPoint(matchId, TeamSide.B) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Recent Points Log + Undo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Puntos registrados (${events.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    enabled = !isLocked && events.isNotEmpty(),
                    onClick = { viewModel.undoLastPoint(matchId) }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                    Text(" Deshacer último")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(events.reversed()) { revIdx, ev ->
                    val pointNumber = events.size - revIdx
                    val teamName = if (ev.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#$pointNumber $teamName (${ev.teamAScoreAfter}-${ev.teamBScoreAfter})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${ev.stonesSinceLastPoint} piedras (P.${ev.stoneNumber})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("¿Finalizar Partido?") },
            text = {
                Text("Se detendrá el contador de piedras y pasarás al resumen para generar y compartir el reporte en PDF.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFinishDialog = false
                        viewModel.finishMatch(matchId) { onMatchFinished(matchId) }
                    }
                ) {
                    Text("Finalizar y Ver Resumen")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text("Seguir jugando")
                }
            }
        )
    }
}

@Composable
private fun TeamScoreCard(
    teamName: String,
    score: Int,
    colorHex: Long,
    enabled: Boolean,
    onScore: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(colorHex))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = teamName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Text(
                text = "$score",
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Button(
                enabled = enabled,
                onClick = onScore,
                colors = ButtonDefaults.buttonColors(containerColor = Color(colorHex)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("+1 PUNTO", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}
