package com.jugger.app.ui

import android.app.Application
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jugger.app.JuggerApplication
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.MatchStatus
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.pdf.MatchPdfGenerator
import com.jugger.app.service.StoneTimerService
import com.jugger.app.service.StoneTimerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class JuggerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as JuggerApplication).repository
    private val pdfGenerator = MatchPdfGenerator(application)

    val teams: StateFlow<List<TeamEntity>> = repository.observeTeams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPlayers: StateFlow<List<PlayerEntity>> = repository.observeAllPlayers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val matches: StateFlow<List<MatchEntity>> = repository.observeMatches()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timerState: StateFlow<StoneTimerState> = StoneTimerService.state

    init {
        // Persist stone timer progress automatically into the active match in Room
        viewModelScope.launch {
            StoneTimerService.state.collect { tState ->
                if (tState.matchId > 0L) {
                    val match = repository.getMatchById(tState.matchId)
                    if (match != null && match.status == MatchStatus.IN_PROGRESS) {
                        if (match.currentHalf != tState.currentHalf ||
                            match.currentStone != tState.currentStone ||
                            match.totalStonesPlayed != tState.totalStonesPlayed
                        ) {
                            repository.updateMatch(
                                match.copy(
                                    currentHalf = tState.currentHalf,
                                    currentStone = tState.currentStone,
                                    totalStonesPlayed = tState.totalStonesPlayed
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun observeMatch(matchId: Long): Flow<MatchEntity?> = repository.observeMatch(matchId)
    fun observeMatchPlayers(matchId: Long): Flow<List<MatchPlayerEntity>> = repository.observeMatchPlayers(matchId)
    fun observePointEvents(matchId: Long): Flow<List<PointEventEntity>> = repository.observePointEvents(matchId)

    fun addTeam(name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertTeam(TeamEntity(name = name.trim(), colorHex = colorHex))
        }
    }

    fun deleteTeam(team: TeamEntity) {
        viewModelScope.launch { repository.deleteTeam(team) }
    }

    fun addPlayer(teamId: Long, name: String, number: String, role: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.insertPlayer(
                PlayerEntity(
                    teamId = teamId,
                    name = name.trim(),
                    number = number.trim(),
                    role = role.ifBlank { "Jugador" }
                )
            )
        }
    }

    fun deletePlayer(player: PlayerEntity) {
        viewModelScope.launch { repository.deletePlayer(player) }
    }

    fun createAndStartMatch(
        title: String,
        teamA: TeamEntity,
        teamB: TeamEntity,
        teamAPlayers: List<PlayerEntity>,
        teamBPlayers: List<PlayerEntity>,
        stoneIntervalMs: Long,
        stonesPerHalf: Int,
        pauseOnScore: Boolean,
        teamASignaturePath: String,
        teamBSignaturePath: String,
        onCreated: (Long) -> Unit
    ) {
        viewModelScope.launch {
            val match = MatchEntity(
                title = title.ifBlank { "${teamA.name} vs ${teamB.name}" },
                teamAId = teamA.id,
                teamBId = teamB.id,
                teamAName = teamA.name,
                teamBName = teamB.name,
                teamAColorHex = teamA.colorHex,
                teamBColorHex = teamB.colorHex,
                stoneIntervalMs = stoneIntervalMs,
                stonesPerHalf = stonesPerHalf,
                pauseOnScore = pauseOnScore,
                teamACaptainSignaturePath = teamASignaturePath,
                teamBCaptainSignaturePath = teamBSignaturePath,
                teamAValidated = teamASignaturePath.isNotBlank(),
                teamBValidated = teamBSignaturePath.isNotBlank()
            )
            val matchPlayers = teamAPlayers.map {
                MatchPlayerEntity(
                    matchId = 0L,
                    playerName = it.name,
                    playerNumber = it.number,
                    playerRole = it.role,
                    teamSide = TeamSide.A
                )
            } + teamBPlayers.map {
                MatchPlayerEntity(
                    matchId = 0L,
                    playerName = it.name,
                    playerNumber = it.number,
                    playerRole = it.role,
                    teamSide = TeamSide.B
                )
            }

            val matchId = repository.createMatch(match, matchPlayers)
            StoneTimerService.configure(
                context = getApplication(),
                matchId = matchId,
                intervalMs = stoneIntervalMs,
                stonesPerHalf = stonesPerHalf,
                currentHalf = 1,
                currentStone = 0,
                totalStonesPlayed = 0
            )
            onCreated(matchId)
        }
    }

    fun resumeExistingMatchInService(match: MatchEntity) {
        val current = StoneTimerService.state.value
        if (current.matchId != match.id) {
            StoneTimerService.configure(
                context = getApplication(),
                matchId = match.id,
                intervalMs = match.stoneIntervalMs,
                stonesPerHalf = match.stonesPerHalf,
                currentHalf = match.currentHalf,
                currentStone = match.currentStone,
                totalStonesPlayed = match.totalStonesPlayed
            )
        }
    }

    fun startTimer() = StoneTimerService.start(getApplication())
    fun pauseTimer() = StoneTimerService.pause(getApplication())
    fun adjustStone(delta: Int) = StoneTimerService.adjustStone(getApplication(), delta)
    fun nextHalf() = StoneTimerService.nextHalf(getApplication())

    fun recordPoint(matchId: Long, teamSide: String) {
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            if (match.status != MatchStatus.IN_PROGRESS) return@launch

            if (match.pauseOnScore && timerState.value.isRunning) {
                StoneTimerService.pause(getApplication())
            }

            val tState = timerState.value
            val currentHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
            val currentStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone
            val totalStones = if (tState.matchId == matchId) tState.totalStonesPlayed else match.totalStonesPlayed

            val existingEvents = repository.getPointEvents(matchId)
            val stonesSinceLast = MatchStatsCalculator.calculateStonesSinceLastPoint(
                currentHalf = currentHalf,
                currentStone = currentStone,
                existingEvents = existingEvents
            )

            val newScoreA = match.teamAScore + if (teamSide == TeamSide.A) 1 else 0
            val newScoreB = match.teamBScore + if (teamSide == TeamSide.B) 1 else 0

            repository.insertPointEvent(
                PointEventEntity(
                    matchId = matchId,
                    teamSide = teamSide,
                    half = currentHalf,
                    stoneNumber = currentStone,
                    stonesSinceLastPoint = stonesSinceLast,
                    teamAScoreAfter = newScoreA,
                    teamBScoreAfter = newScoreB
                )
            )
            repository.updateMatch(
                match.copy(
                    teamAScore = newScoreA,
                    teamBScore = newScoreB,
                    currentHalf = currentHalf,
                    currentStone = currentStone,
                    totalStonesPlayed = totalStones
                )
            )
        }
    }

    fun undoLastPoint(matchId: Long) {
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            val events = repository.getPointEvents(matchId)
            val lastEvent = events.lastOrNull() ?: return@launch

            repository.deletePointEvent(lastEvent)
            val newScoreA = (match.teamAScore - if (lastEvent.teamSide == TeamSide.A) 1 else 0).coerceAtLeast(0)
            val newScoreB = (match.teamBScore - if (lastEvent.teamSide == TeamSide.B) 1 else 0).coerceAtLeast(0)
            repository.updateMatch(
                match.copy(
                    teamAScore = newScoreA,
                    teamBScore = newScoreB
                )
            )
        }
    }

    fun finishMatch(matchId: Long, onFinished: () -> Unit) {
        viewModelScope.launch {
            StoneTimerService.stop(getApplication())
            val match = repository.getMatchById(matchId)
            if (match != null) {
                val tState = timerState.value
                val finalHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
                val finalStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone
                val finalTotal = if (tState.matchId == matchId) tState.totalStonesPlayed else match.totalStonesPlayed
                repository.updateMatch(
                    match.copy(
                        currentHalf = finalHalf,
                        currentStone = finalStone,
                        totalStonesPlayed = finalTotal,
                        status = MatchStatus.FINISHED
                    )
                )
            }
            onFinished()
        }
    }

    fun deleteMatch(match: MatchEntity) {
        viewModelScope.launch { repository.deleteMatch(match) }
    }

    fun generateAndSharePdf(matchId: Long, onResult: (File?, String?) -> Unit) {
        viewModelScope.launch {
            try {
                val match = repository.getMatchById(matchId)
                    ?: return@launch onResult(null, "No se encontró el partido")
                val players = repository.getMatchPlayers(matchId)
                val events = repository.getPointEvents(matchId)

                val file = withContext(Dispatchers.IO) {
                    pdfGenerator.generate(match, players, events)
                }
                onResult(file, null)
            } catch (e: Exception) {
                onResult(null, e.localizedMessage ?: "Error al generar el PDF")
            }
        }
    }

    fun buildSharePdfIntent(file: File): Intent {
        val context = getApplication<Application>()
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Acta de partido de Jugger")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
