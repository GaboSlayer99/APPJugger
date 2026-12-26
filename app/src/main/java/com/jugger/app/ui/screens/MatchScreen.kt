package com.jugger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.IncidentType
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.FoulRulesHelper
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.ui.JuggerViewModel
import com.jugger.app.ui.components.BrandCard
import com.jugger.app.ui.components.FoulDialog
import com.jugger.app.ui.components.TricolorSignatureBar
import com.jugger.app.ui.theme.BebasNeueFontFamily
import com.jugger.app.ui.theme.JuggerColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchScreen(
    matchId: Long,
    viewModel: JuggerViewModel,
    onMatchFinished: (Long) -> Unit
) {
    val match by viewModel.observeMatch(matchId).collectAsState(initial = null)
    val players by viewModel.observeMatchPlayers(matchId).collectAsState(initial = emptyList())
    val events by viewModel.observePointEvents(matchId).collectAsState(initial = emptyList())
    val incidents by viewModel.observeMatchIncidents(matchId).collectAsState(initial = emptyList())
    val fouls by viewModel.observeMatchFouls(matchId).collectAsState(initial = emptyList())
    val timerState by viewModel.timerState.collectAsState()

    var isLocked by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showAnnulDialog by remember { mutableStateOf(false) }
    var showRepeatPlayDialog by remember { mutableStateOf(false) }
    var showTimeoutCaptainDialog by remember { mutableStateOf(false) }
    var showNewFoulDialog by remember { mutableStateOf(false) }
    var editingFoul by remember { mutableStateOf<MatchFoulEntity?>(null) }

    LaunchedEffect(match?.id) {
        match?.let { viewModel.resumeExistingMatchInService(it) }
    }

    val activeMatch = match ?: return

    val currentHalf = if (timerState.matchId == matchId) timerState.currentHalf else activeMatch.currentHalf
    val currentStone = if (timerState.matchId == matchId) timerState.currentStone else activeMatch.currentStone
    val totalStonesPlayed = if (timerState.matchId == matchId) timerState.totalStonesPlayed else activeMatch.totalStonesPlayed
    val stonesPerHalf = activeMatch.stonesPerHalf
    val isRunning = timerState.matchId == matchId && timerState.isRunning
    val halfCompleted = timerState.matchId == matchId && timerState.halfCompleted

    val isTimeoutActive = timerState.matchId == matchId && timerState.isTimeoutActive
    val isTimeoutRunning = timerState.matchId == matchId && timerState.isTimeoutRunning
    val timeoutStone = timerState.timeoutStone
    val timeoutLimit = timerState.timeoutLimit
    val timeoutCompleted = timerState.timeoutCompleted
    val timeoutRequestedBy = timerState.timeoutRequestedBy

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
            Column {
                TricolorSignatureBar()
                TopAppBar(
                    title = {
                        Column {
                            Text(activeMatch.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(halfTitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
                            enabled = !isLocked && !isTimeoutActive,
                            onClick = { showFinishDialog = true }
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = "Finalizar partido")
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
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Independent 20-Stone Reorganization Timeout Card
            if (isTimeoutActive) {
                BrandCard(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    borderColor = JuggerColors.Oro
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "REORGANIZACIÓN ($timeoutLimit PIEDRAS)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (timeoutRequestedBy.isNotBlank()) {
                            Text(
                                text = "Capitán: $timeoutRequestedBy",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "Tiempo de juego pausado en Piedra $currentStone",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "$timeoutStone / $timeoutLimit",
                            fontFamily = BebasNeueFontFamily,
                            fontSize = 52.sp,
                            letterSpacing = 1.5.sp,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        if (timeoutLimit > 0) {
                            LinearProgressIndicator(
                                progress = { (timeoutStone.toFloat() / timeoutLimit.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (timeoutCompleted) {
                            Text(
                                text = "¡$timeoutLimit piedras completadas!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                enabled = !isLocked,
                                onClick = { viewModel.finishReorgTimeout() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text("CONTINUAR PARTIDO", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    enabled = !isLocked,
                                    onClick = {
                                        if (isTimeoutRunning) viewModel.pauseReorgTimeout() else viewModel.resumeReorgTimeout()
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTimeoutRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null
                                    )
                                    Text(
                                        text = if (isTimeoutRunning) " PAUSAR" else " REANUDAR",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                OutlinedButton(
                                    enabled = !isLocked,
                                    onClick = { viewModel.finishReorgTimeout() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Text("VOLVER", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Stone Counter Card
            BrandCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (currentHalf <= 2) "PIEDRAS ($halfTitle)" else "PIEDRAS (PRÓRROGA)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (currentHalf <= 2) "$currentStone / $stonesPerHalf" else "$currentStone",
                        fontFamily = BebasNeueFontFamily,
                        fontSize = 62.sp,
                        letterSpacing = 1.5.sp,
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
                            enabled = !isLocked && !isTimeoutActive && currentStone > 0,
                            onClick = { viewModel.adjustStone(-1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("-1", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            enabled = !isLocked && !isTimeoutActive && !halfCompleted,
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
                            enabled = !isLocked && !isTimeoutActive,
                            onClick = { viewModel.adjustStone(1) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+1", fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            enabled = !isLocked && !isTimeoutActive && !halfCompleted,
                            onClick = { showTimeoutCaptainDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null)
                            Text(" 20 Piedras", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            enabled = !isLocked,
                            onClick = { showNewFoulDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null)
                            Text(" Falta", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            enabled = !isLocked && !isTimeoutActive && stonesInCurrentPoint > 0,
                            onClick = { showRepeatPlayDialog = true }
                        ) {
                            Icon(Icons.Default.Replay, contentDescription = null)
                            Text(" Repetir jugada")
                        }

                        if (halfCompleted || currentHalf < 2) {
                            TextButton(
                                enabled = !isLocked && !isTimeoutActive,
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
            }

            // Active Suspensions / Expulsions Banner (Cap. 5.4 & 5.5)
            val activeSanctions = remember(fouls) {
                fouls.filter { it.suspensionRoundsRemaining > 0 || it.isExpelled }
            }
            if (activeSanctions.isNotEmpty()) {
                BrandCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    borderColor = JuggerColors.Carmesi
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "SANCIONES ACTIVAS EN CANCHA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        activeSanctions.forEach { f ->
                            val teamName = if (f.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
                            val numStr = if (f.playerNumber.isNotBlank()) "#${f.playerNumber} " else ""
                            val statusStr = if (f.isExpelled) {
                                "EXPULSADO"
                            } else {
                                "Suspendido: ${f.suspensionRoundsRemaining} ronda(s) restante(s)"
                            }
                            Text(
                                text = "• $numStr${f.playerName} ($teamName) — $statusStr",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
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
                    enabled = !isLocked && !isTimeoutActive,
                    onScore = { viewModel.recordPoint(matchId, TeamSide.A) },
                    modifier = Modifier.weight(1f)
                )
                TeamScoreCard(
                    teamName = activeMatch.teamBName,
                    score = activeMatch.teamBScore,
                    colorHex = activeMatch.teamBColorHex,
                    enabled = !isLocked && !isTimeoutActive,
                    onScore = { viewModel.recordPoint(matchId, TeamSide.B) },
                    modifier = Modifier.weight(1f)
                )
            }

            // Recent Points Log + Annul Point
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Puntos (${events.size}) • Faltas (${fouls.size}) • Inc. (${incidents.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    enabled = !isLocked && !isTimeoutActive && events.isNotEmpty(),
                    onClick = { showAnnulDialog = true }
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                    Text(" Anular punto")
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

                if (fouls.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Faltas y sanciones (${fouls.size}) — toca para editar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    itemsIndexed(fouls.reversed()) { _, f ->
                        val teamName = if (f.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
                        val sevLabel = FoulRulesHelper.severityShortLabel(f.severity).uppercase()
                        val numStr = if (f.playerNumber.isNotBlank()) "#${f.playerNumber} " else ""
                        val cardBg = when (f.severity) {
                            FoulSeverity.SEVERE, FoulSeverity.MEDIUM -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isLocked) { editingFoul = f },
                            colors = CardDefaults.cardColors(containerColor = cardBg)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "[$sevLabel • M${f.half} P.${f.stoneNumber}] $numStr${f.playerName} ($teamName)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${f.summary} — ${f.actionTaken}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                if (incidents.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Registro arbitral",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    itemsIndexed(incidents.reversed()) { _, inc ->
                        val badge = when (inc.type) {
                            IncidentType.POINT_ANNULLED -> "ANULACIÓN"
                            IncidentType.PLAY_REPEATED -> "REPETICIÓN"
                            else -> "20 PIEDRAS"
                        }
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = "[$badge • M${inc.half}] ${inc.details}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTimeoutCaptainDialog) {
        AlertDialog(
            onDismissRequest = { showTimeoutCaptainDialog = false },
            title = { Text("Solicitar 20 piedras") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Selecciona qué capitán solicita el tiempo de reorganización. " +
                            "El partido se pausará en la piedra $currentStone y quedará registrado en el acta."
                    )
                    Button(
                        onClick = {
                            showTimeoutCaptainDialog = false
                            viewModel.requestReorgTimeout(matchId, TeamSide.A, 20)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(activeMatch.teamAColorHex)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Capitán — ${activeMatch.teamAName}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            showTimeoutCaptainDialog = false
                            viewModel.requestReorgTimeout(matchId, TeamSide.B, 20)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(activeMatch.teamBColorHex)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Capitán — ${activeMatch.teamBName}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTimeoutCaptainDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showRepeatPlayDialog) {
        val preview = MatchStatsCalculator.calculateStateToRepeatCurrentPlay(
            currentHalf = currentHalf,
            currentStone = currentStone,
            totalStonesPlayed = totalStonesPlayed,
            existingEvents = events
        )
        AlertDialog(
            onDismissRequest = { showRepeatPlayDialog = false },
            title = { Text("¿Repetir jugada actual?") },
            text = {
                Text(
                    "El marcador no cambiará.\n\n" +
                        "El contador se pausará y volverá de la piedra $currentStone a la piedra ${preview.restoredStone} " +
                        "($halfTitle), restaurando ${preview.stonesRestored} piedras para reiniciar la jugada. " +
                        "Quedará registrado en el reporte arbitral."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRepeatPlayDialog = false
                        viewModel.repeatCurrentPlay(matchId, "Sin consenso arbitral")
                    }
                ) {
                    Text("Repetir y Restaurar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRepeatPlayDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showAnnulDialog) {
        val lastEvent = events.lastOrNull()
        if (lastEvent != null) {
            val preview = MatchStatsCalculator.calculateStateBeforeLastPoint(
                lastEvent = lastEvent,
                currentHalf = currentHalf,
                currentStone = currentStone,
                totalStonesPlayed = totalStonesPlayed
            )
            val lastTeamName = if (lastEvent.teamSide == TeamSide.A) activeMatch.teamAName else activeMatch.teamBName
            val restoredHalfTitle = when (preview.restoredHalf) {
                1 -> "1.ª Mitad"
                2 -> "2.ª Mitad"
                else -> "Prórroga"
            }

            AlertDialog(
                onDismissRequest = { showAnnulDialog = false },
                title = { Text("¿Anular último punto?") },
                text = {
                    Text(
                        "Se anulará el punto de $lastTeamName.\n\n" +
                            "El contador se pausará y volverá a la piedra ${preview.restoredStone} ($restoredHalfTitle), " +
                            "restaurando ${preview.stonesRestored} piedras para reiniciar la jugada. " +
                            "Esta acción quedará registrada en el reporte arbitral."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showAnnulDialog = false
                            viewModel.undoLastPoint(matchId)
                        }
                    ) {
                        Text("Anular y Restaurar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAnnulDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
        } else {
            showAnnulDialog = false
        }
    }

    if (showNewFoulDialog) {
        FoulDialog(
            match = activeMatch,
            players = players,
            existingFouls = fouls,
            currentHalf = currentHalf,
            currentStone = currentStone,
            onDismiss = { showNewFoulDialog = false },
            onConfirmNew = { severity, teamSide, playerName, playerNumber, playerRole, gamePhase,
                             refereeRole, refereeName, summary, actionTaken, hasVideo, hasPhoto,
                             witnesses, observations, sentToCommittee, pauseMatch ->
                showNewFoulDialog = false
                viewModel.recordFoul(
                    matchId = matchId,
                    severity = severity,
                    teamSide = teamSide,
                    playerName = playerName,
                    playerNumber = playerNumber,
                    playerRole = playerRole,
                    gamePhase = gamePhase,
                    refereeRole = refereeRole,
                    refereeName = refereeName,
                    summary = summary,
                    actionTaken = actionTaken,
                    hasVideo = hasVideo,
                    hasPhoto = hasPhoto,
                    witnesses = witnesses,
                    observations = observations,
                    sentToCommittee = sentToCommittee,
                    pauseMatch = pauseMatch
                )
            }
        )
    }

    editingFoul?.let { foulToEdit ->
        FoulDialog(
            match = activeMatch,
            players = players,
            existingFouls = fouls,
            currentHalf = currentHalf,
            currentStone = currentStone,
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
    BrandCard(modifier = modifier) {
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
                fontFamily = BebasNeueFontFamily,
                fontSize = 54.sp,
                letterSpacing = 1.sp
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
