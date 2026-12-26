package com.jugger.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.TeamEntity
import com.jugger.app.ui.JuggerViewModel
import com.jugger.app.ui.components.BrandCard
import com.jugger.app.ui.components.SignaturePadDialog
import com.jugger.app.ui.components.TricolorSignatureBar
import com.jugger.app.ui.theme.JuggerColors
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchSetupScreen(
    viewModel: JuggerViewModel,
    onBack: () -> Unit,
    onManageTeams: () -> Unit,
    onMatchCreated: (Long) -> Unit
) {
    val teams by viewModel.teams.collectAsState()
    val allPlayers by viewModel.allPlayers.collectAsState()

    var matchTitle by remember { mutableStateOf("") }
    var selectedTeamA by remember { mutableStateOf<TeamEntity?>(null) }
    var selectedTeamB by remember { mutableStateOf<TeamEntity?>(null) }
    var stonesPerHalfText by remember { mutableStateOf("100") }
    var intervalSecondsText by remember { mutableStateOf("1.5") }
    var pauseOnScore by remember { mutableStateOf(true) }

    val selectedPlayerIds = remember { mutableStateMapOf<Long, Boolean>() }

    var teamASignaturePath by remember { mutableStateOf("") }
    var teamBSignaturePath by remember { mutableStateOf("") }
    var signingTeamSide by remember { mutableStateOf<String?>(null) }

    val teamAPlayers = remember(selectedTeamA, allPlayers) {
        val id = selectedTeamA?.id ?: return@remember emptyList()
        allPlayers.filter { it.teamId == id }
    }
    val teamBPlayers = remember(selectedTeamB, allPlayers) {
        val id = selectedTeamB?.id ?: return@remember emptyList()
        allPlayers.filter { it.teamId == id }
    }

    val activePlayersA = teamAPlayers.filter { selectedPlayerIds[it.id] ?: true }
    val activePlayersB = teamBPlayers.filter { selectedPlayerIds[it.id] ?: true }

    val canStart = selectedTeamA != null &&
        selectedTeamB != null &&
        selectedTeamA?.id != selectedTeamB?.id &&
        activePlayersA.isNotEmpty() &&
        activePlayersB.isNotEmpty() &&
        teamASignaturePath.isNotBlank() &&
        teamBSignaturePath.isNotBlank()

    Scaffold(
        topBar = {
            Column {
                TricolorSignatureBar()
                TopAppBar(
                    title = { Text("CONFIGURAR PARTIDO", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
            if (teams.size < 2) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Necesitas al menos 2 equipos con jugadores registrados.",
                            fontWeight = FontWeight.Bold
                        )
                        Button(onClick = onManageTeams) {
                            Text("Ir a Equipos y Jugadores")
                        }
                    }
                }
            }

            OutlinedTextField(
                value = matchTitle,
                onValueChange = { matchTitle = it },
                label = { Text("Nombre del partido / torneo (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stonesPerHalfText,
                    onValueChange = { stonesPerHalfText = it.filter { c -> c.isDigit() } },
                    label = { Text("Piedras / mitad") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = intervalSecondsText,
                    onValueChange = { intervalSecondsText = it },
                    label = { Text("Seg. / piedra") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pausar piedras automáticamente al anotar", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = pauseOnScore, onCheckedChange = { pauseOnScore = it })
            }

            // Team A Selection + Roster + Captain Signature
            TeamValidationCard(
                label = "Equipo A",
                teams = teams,
                selectedTeam = selectedTeamA,
                players = teamAPlayers,
                selectedPlayerIds = selectedPlayerIds,
                signaturePath = teamASignaturePath,
                onSelectTeam = {
                    selectedTeamA = it
                    teamASignaturePath = ""
                },
                onTogglePlayer = { playerId, checked ->
                    selectedPlayerIds[playerId] = checked
                    teamASignaturePath = "" // Require re-signing if roster changes
                },
                onSignClick = { signingTeamSide = "A" }
            )

            // Team B Selection + Roster + Captain Signature
            TeamValidationCard(
                label = "Equipo B",
                teams = teams,
                selectedTeam = selectedTeamB,
                players = teamBPlayers,
                selectedPlayerIds = selectedPlayerIds,
                signaturePath = teamBSignaturePath,
                onSelectTeam = {
                    selectedTeamB = it
                    teamBSignaturePath = ""
                },
                onTogglePlayer = { playerId, checked ->
                    selectedPlayerIds[playerId] = checked
                    teamBSignaturePath = ""
                },
                onSignClick = { signingTeamSide = "B" }
            )

            if (selectedTeamA != null && selectedTeamA?.id == selectedTeamB?.id) {
                Text(
                    text = "Selecciona dos equipos diferentes.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                enabled = canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                onClick = {
                    val tA = selectedTeamA ?: return@Button
                    val tB = selectedTeamB ?: return@Button
                    val stonesPerHalf = stonesPerHalfText.toIntOrNull()?.coerceIn(10, 500) ?: 100
                    val intervalMs = ((intervalSecondsText.toDoubleOrNull() ?: 1.5) * 1000)
                        .toLong()
                        .coerceIn(500L, 10000L)

                    viewModel.createAndStartMatch(
                        title = matchTitle,
                        teamA = tA,
                        teamB = tB,
                        teamAPlayers = activePlayersA,
                        teamBPlayers = activePlayersB,
                        stoneIntervalMs = intervalMs,
                        stonesPerHalf = stonesPerHalf,
                        pauseOnScore = pauseOnScore,
                        teamASignaturePath = teamASignaturePath,
                        teamBSignaturePath = teamBSignaturePath,
                        onCreated = onMatchCreated
                    )
                }
            ) {
                Text(
                    text = if (canStart) {
                        "Iniciar Partido"
                    } else {
                        "Faltan jugadores o firmas de capitanes"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (signingTeamSide == "A" && selectedTeamA != null) {
        SignaturePadDialog(
            teamName = selectedTeamA!!.name,
            playerCount = activePlayersA.size,
            onDismiss = { signingTeamSide = null },
            onSignatureSaved = { path ->
                teamASignaturePath = path
                signingTeamSide = null
            }
        )
    }

    if (signingTeamSide == "B" && selectedTeamB != null) {
        SignaturePadDialog(
            teamName = selectedTeamB!!.name,
            playerCount = activePlayersB.size,
            onDismiss = { signingTeamSide = null },
            onSignatureSaved = { path ->
                teamBSignaturePath = path
                signingTeamSide = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamValidationCard(
    label: String,
    teams: List<TeamEntity>,
    selectedTeam: TeamEntity?,
    players: List<PlayerEntity>,
    selectedPlayerIds: Map<Long, Boolean>,
    signaturePath: String,
    onSelectTeam: (TeamEntity) -> Unit,
    onTogglePlayer: (Long, Boolean) -> Unit,
    onSignClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    BrandCard {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = selectedTeam?.name ?: "Seleccionar equipo...",
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    teams.forEach { team ->
                        DropdownMenuItem(
                            text = { Text(team.name) },
                            onClick = {
                                onSelectTeam(team)
                                expanded = false
                            }
                        )
                    }
                }
            }

            if (selectedTeam != null) {
                if (players.isEmpty()) {
                    Text(
                        text = "Este equipo no tiene jugadores. Añádelos en 'Equipos'.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    Text(
                        text = "Lista de jugadores presentes:",
                        style = MaterialTheme.typography.labelMedium
                    )
                    players.forEach { player ->
                        val checked = selectedPlayerIds[player.id] ?: true
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onTogglePlayer(player.id, it) }
                            )
                            val num = if (player.number.isNotBlank()) "#${player.number} " else ""
                            Text("$num${player.name} (${player.role})", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    val isSigned = signaturePath.isNotBlank() && File(signaturePath).exists()
                    if (isSigned) {
                        val bmp = remember(signaturePath) { BitmapFactory.decodeFile(signaturePath) }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = JuggerColors.VerdeSeguro
                            )
                            Text(
                                text = "Equipo validado por el capitán",
                                color = JuggerColors.VerdeSeguro,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Firma del capitán",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .padding(4.dp)
                            )
                        }
                    }

                    val activeCount = players.count { selectedPlayerIds[it.id] ?: true }
                    OutlinedButton(
                        enabled = activeCount > 0,
                        onClick = onSignClick,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Draw, contentDescription = null)
                        Text(if (isSigned) " Volver a firmar lista" else " Firmar lista (Capitán)")
                    }
                }
            }
        }
    }
}
