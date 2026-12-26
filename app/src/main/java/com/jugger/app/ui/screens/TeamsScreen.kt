package com.jugger.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jugger.app.data.model.TeamEntity
import com.jugger.app.ui.JuggerViewModel
import com.jugger.app.ui.components.BrandCard
import com.jugger.app.ui.components.TricolorSignatureBar
import com.jugger.app.ui.theme.TeamColorPresets

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamsScreen(
    viewModel: JuggerViewModel,
    onBack: () -> Unit
) {
    val teams by viewModel.teams.collectAsState()
    val players by viewModel.allPlayers.collectAsState()

    var showAddTeamDialog by remember { mutableStateOf(false) }
    var teamForNewPlayer by remember { mutableStateOf<TeamEntity?>(null) }

    Scaffold(
        topBar = {
            Column {
                TricolorSignatureBar()
                TopAppBar(
                    title = { Text("EQUIPOS Y JUGADORES", style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                        }
                    }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddTeamDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Nuevo equipo")
            }
        }
    ) { padding ->
        if (teams.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No hay equipos creados. Pulsa + para añadir un equipo y sus jugadores.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(teams, key = { it.id }) { team ->
                    val teamPlayers = players.filter { it.teamId == team.id }
                    BrandCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(team.colorHex))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = team.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Row {
                                    IconButton(onClick = { teamForNewPlayer = team }) {
                                        Icon(Icons.Default.PersonAdd, contentDescription = "Añadir jugador")
                                    }
                                    IconButton(onClick = { viewModel.deleteTeam(team) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Eliminar equipo")
                                    }
                                }
                            }

                            if (teamPlayers.isEmpty()) {
                                Text(
                                    text = "Sin jugadores aún. Usa el ícono + para añadir jugadores.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                )
                            } else {
                                teamPlayers.forEach { player ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        val num = if (player.number.isNotBlank()) "#${player.number} " else ""
                                        Text(
                                            text = "• $num${player.name} (${player.role})",
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        IconButton(
                                            onClick = { viewModel.deletePlayer(player) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Quitar jugador",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTeamDialog) {
        var name by remember { mutableStateOf("") }
        var selectedColor by remember { mutableLongStateOf(TeamColorPresets.first()) }

        AlertDialog(
            onDismissRequest = { showAddTeamDialog = false },
            title = { Text("Nuevo Equipo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Nombre del equipo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Color del equipo", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TeamColorPresets.forEach { colorHex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorHex))
                                    .border(
                                        width = if (selectedColor == colorHex) 3.dp else 1.dp,
                                        color = if (selectedColor == colorHex) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = colorHex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = name.isNotBlank(),
                    onClick = {
                        viewModel.addTeam(name, selectedColor)
                        showAddTeamDialog = false
                    }
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTeamDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    teamForNewPlayer?.let { targetTeam ->
        var playerName by remember { mutableStateOf("") }
        var playerNumber by remember { mutableStateOf("") }
        var playerRole by remember { mutableStateOf("Pompfer") }

        AlertDialog(
            onDismissRequest = { teamForNewPlayer = null },
            title = { Text("Añadir jugador a ${targetTeam.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = playerName,
                        onValueChange = { playerName = it },
                        label = { Text("Nombre o apodo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = playerNumber,
                        onValueChange = { playerNumber = it },
                        label = { Text("Dorsal (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = playerRole,
                        onValueChange = { playerRole = it },
                        label = { Text("Rol (Corredor/Qwik, Pompfer, Cadena...)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = playerName.isNotBlank(),
                    onClick = {
                        viewModel.addPlayer(targetTeam.id, playerName, playerNumber, playerRole)
                        teamForNewPlayer = null
                    }
                ) {
                    Text("Añadir")
                }
            },
            dismissButton = {
                TextButton(onClick = { teamForNewPlayer = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
