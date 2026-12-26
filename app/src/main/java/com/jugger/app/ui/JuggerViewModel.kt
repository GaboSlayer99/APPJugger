package com.jugger.app.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jugger.app.JuggerApplication
import com.jugger.app.data.model.FoulSeverity
import com.jugger.app.data.model.IncidentType
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchIncidentEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.MatchStatus
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamEntity
import com.jugger.app.data.model.TeamSide
import com.jugger.app.domain.FoulRulesHelper
import com.jugger.app.domain.MatchStatsCalculator
import com.jugger.app.pdf.MatchPdfGenerator
import com.jugger.app.service.StoneTimerService
import com.jugger.app.service.StoneTimerState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class JuggerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as JuggerApplication).repository
    private val pdfGenerator = MatchPdfGenerator(application)
    private val uiPrefs = application.getSharedPreferences("jugger_brand_prefs", Context.MODE_PRIVATE)

    private val _isDarkTheme = MutableStateFlow(uiPrefs.getBoolean("dark_theme", false))
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _isArbitralLine = MutableStateFlow(uiPrefs.getBoolean("arbitral_line", true))
    val isArbitralLine: StateFlow<Boolean> = _isArbitralLine.asStateFlow()

    fun toggleDarkTheme() {
        val next = !_isDarkTheme.value
        _isDarkTheme.value = next
        uiPrefs.edit().putBoolean("dark_theme", next).apply()
    }

    fun setArbitralLine(arbitral: Boolean) {
        _isArbitralLine.value = arbitral
        uiPrefs.edit().putBoolean("arbitral_line", arbitral).apply()
    }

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
    fun observeMatchIncidents(matchId: Long): Flow<List<MatchIncidentEntity>> = repository.observeMatchIncidents(matchId)
    fun observeMatchFouls(matchId: Long): Flow<List<MatchFoulEntity>> = repository.observeMatchFouls(matchId)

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

    fun requestReorgTimeout(matchId: Long, teamSide: String, stones: Int = 20) {
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            if (match.status != MatchStatus.IN_PROGRESS) return@launch

            val tState = timerState.value
            val currentHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
            val currentStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone
            val teamName = if (teamSide == TeamSide.A) match.teamAName else match.teamBName

            StoneTimerService.startTimeout(
                context = getApplication(),
                limit = stones,
                requestedBy = teamName
            )

            repository.insertMatchIncident(
                MatchIncidentEntity(
                    matchId = matchId,
                    type = IncidentType.TIMEOUT_REQUESTED,
                    teamSide = teamSide,
                    half = currentHalf,
                    stoneAtEvent = currentStone,
                    details = "Capitán de $teamName solicitó $stones piedras de reorganización (P.$currentStone)"
                )
            )
        }
    }

    fun pauseReorgTimeout() = StoneTimerService.pauseTimeout(getApplication())
    fun resumeReorgTimeout() = StoneTimerService.resumeTimeout(getApplication())
    fun finishReorgTimeout() = StoneTimerService.finishTimeout(getApplication())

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

            // Advance active medium-foul round suspensions by 1 completed round
            val updatedFouls = FoulRulesHelper.advanceSuspensionsAfterPoint(repository.getMatchFouls(matchId))
            updatedFouls.forEach { repository.updateMatchFoul(it) }
        }
    }

    fun recordFoul(
        matchId: Long,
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
    ) {
        if (playerName.isBlank() || summary.isBlank()) return
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            if (match.status != MatchStatus.IN_PROGRESS) return@launch

            if ((pauseMatch || severity == FoulSeverity.SEVERE) && timerState.value.isRunning) {
                StoneTimerService.pause(getApplication())
            }

            val tState = timerState.value
            val currentHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
            val currentStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone

            val suspensionRounds = FoulRulesHelper.defaultSuspensionRoundsFor(severity)
            val isExpelled = severity == FoulSeverity.SEVERE
            val finalAction = actionTaken.ifBlank { FoulRulesHelper.defaultActionFor(severity) }

            repository.insertMatchFoul(
                MatchFoulEntity(
                    matchId = matchId,
                    severity = severity,
                    teamSide = teamSide,
                    playerName = playerName.trim(),
                    playerNumber = playerNumber.trim(),
                    playerRole = playerRole.trim(),
                    half = currentHalf,
                    stoneNumber = currentStone,
                    gamePhase = gamePhase.trim(),
                    refereeRole = refereeRole.ifBlank { "AC" },
                    refereeName = refereeName.trim(),
                    summary = summary.trim(),
                    actionTaken = finalAction.trim(),
                    hasVideo = hasVideo,
                    hasPhoto = hasPhoto,
                    witnesses = witnesses.trim(),
                    observations = observations.trim(),
                    sentToCommittee = sentToCommittee || isExpelled,
                    suspensionRoundsTotal = suspensionRounds,
                    suspensionRoundsRemaining = suspensionRounds,
                    isExpelled = isExpelled
                )
            )
        }
    }

    fun updateFoul(foul: MatchFoulEntity) {
        viewModelScope.launch { repository.updateMatchFoul(foul) }
    }

    fun deleteFoul(foul: MatchFoulEntity) {
        viewModelScope.launch { repository.deleteMatchFoul(foul) }
    }

    fun undoLastPoint(matchId: Long) {
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            if (match.status != MatchStatus.IN_PROGRESS) return@launch
            val events = repository.getPointEvents(matchId)
            val lastEvent = events.lastOrNull() ?: return@launch

            val tState = timerState.value
            val currentHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
            val currentStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone
            val totalStones = if (tState.matchId == matchId) tState.totalStonesPlayed else match.totalStonesPlayed

            val rollback = MatchStatsCalculator.calculateStateBeforeLastPoint(
                lastEvent = lastEvent,
                currentHalf = currentHalf,
                currentStone = currentStone,
                totalStonesPlayed = totalStones
            )

            val teamName = if (lastEvent.teamSide == TeamSide.A) match.teamAName else match.teamBName

            // Restore service first (pauses timer and reverts stones)
            StoneTimerService.restoreState(
                context = getApplication(),
                currentHalf = rollback.restoredHalf,
                currentStone = rollback.restoredStone,
                totalStonesPlayed = rollback.restoredTotalStones
            )

            repository.deletePointEvent(lastEvent)
            repository.insertMatchIncident(
                MatchIncidentEntity(
                    matchId = matchId,
                    type = IncidentType.POINT_ANNULLED,
                    teamSide = lastEvent.teamSide,
                    half = rollback.restoredHalf,
                    stoneAtEvent = currentStone,
                    restoredToStone = rollback.restoredStone,
                    stonesRestored = rollback.stonesRestored,
                    details = "Punto anulado a $teamName (P.$currentStone → P.${rollback.restoredStone}, ${rollback.stonesRestored} piedras restauradas)"
                )
            )

            val newScoreA = (match.teamAScore - if (lastEvent.teamSide == TeamSide.A) 1 else 0).coerceAtLeast(0)
            val newScoreB = (match.teamBScore - if (lastEvent.teamSide == TeamSide.B) 1 else 0).coerceAtLeast(0)
            repository.updateMatch(
                match.copy(
                    teamAScore = newScoreA,
                    teamBScore = newScoreB,
                    currentHalf = rollback.restoredHalf,
                    currentStone = rollback.restoredStone,
                    totalStonesPlayed = rollback.restoredTotalStones
                )
            )

            // Restore 1 round to active suspensions when the last point is annulled
            val revertedFouls = FoulRulesHelper.revertSuspensionsAfterAnnul(repository.getMatchFouls(matchId))
            revertedFouls.forEach { repository.updateMatchFoul(it) }
        }
    }

    fun repeatCurrentPlay(matchId: Long, reason: String = "Sin consenso arbitral") {
        viewModelScope.launch {
            val match = repository.getMatchById(matchId) ?: return@launch
            if (match.status != MatchStatus.IN_PROGRESS) return@launch

            val tState = timerState.value
            val currentHalf = if (tState.matchId == matchId) tState.currentHalf else match.currentHalf
            val currentStone = if (tState.matchId == matchId) tState.currentStone else match.currentStone
            val totalStones = if (tState.matchId == matchId) tState.totalStonesPlayed else match.totalStonesPlayed

            val events = repository.getPointEvents(matchId)
            val rollback = MatchStatsCalculator.calculateStateToRepeatCurrentPlay(
                currentHalf = currentHalf,
                currentStone = currentStone,
                totalStonesPlayed = totalStones,
                existingEvents = events
            )

            if (rollback.stonesRestored <= 0) return@launch

            val cleanReason = reason.ifBlank { "Sin consenso arbitral" }.trim()

            StoneTimerService.restoreState(
                context = getApplication(),
                currentHalf = rollback.restoredHalf,
                currentStone = rollback.restoredStone,
                totalStonesPlayed = rollback.restoredTotalStones
            )

            repository.insertMatchIncident(
                MatchIncidentEntity(
                    matchId = matchId,
                    type = IncidentType.PLAY_REPEATED,
                    teamSide = "",
                    half = rollback.restoredHalf,
                    stoneAtEvent = currentStone,
                    restoredToStone = rollback.restoredStone,
                    stonesRestored = rollback.stonesRestored,
                    details = "Jugada repetida ($cleanReason): P.$currentStone → P.${rollback.restoredStone} (${rollback.stonesRestored} piedras restauradas)"
                )
            )

            repository.updateMatch(
                match.copy(
                    currentHalf = rollback.restoredHalf,
                    currentStone = rollback.restoredStone,
                    totalStonesPlayed = rollback.restoredTotalStones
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
                val incidents = repository.getMatchIncidents(matchId)
                val fouls = repository.getMatchFouls(matchId)

                val file = withContext(Dispatchers.IO) {
                    pdfGenerator.generate(match, players, events, incidents, fouls)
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
