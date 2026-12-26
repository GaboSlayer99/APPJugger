package com.jugger.app.data.repository

import com.jugger.app.data.local.JuggerDao
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchIncidentEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamEntity
import kotlinx.coroutines.flow.Flow

class JuggerRepository(private val dao: JuggerDao) {
    fun observeTeams(): Flow<List<TeamEntity>> = dao.observeTeams()
    fun observeAllPlayers(): Flow<List<PlayerEntity>> = dao.observeAllPlayers()
    fun observePlayersByTeam(teamId: Long): Flow<List<PlayerEntity>> = dao.observePlayersByTeam(teamId)
    fun observeMatches(): Flow<List<MatchEntity>> = dao.observeMatches()
    fun observeMatch(matchId: Long): Flow<MatchEntity?> = dao.observeMatch(matchId)
    fun observeMatchPlayers(matchId: Long): Flow<List<MatchPlayerEntity>> = dao.observeMatchPlayers(matchId)
    fun observePointEvents(matchId: Long): Flow<List<PointEventEntity>> = dao.observePointEvents(matchId)
    fun observeMatchIncidents(matchId: Long): Flow<List<MatchIncidentEntity>> = dao.observeMatchIncidents(matchId)
    fun observeMatchFouls(matchId: Long): Flow<List<MatchFoulEntity>> = dao.observeMatchFouls(matchId)

    suspend fun insertTeam(team: TeamEntity): Long = dao.insertTeam(team)
    suspend fun updateTeam(team: TeamEntity) = dao.updateTeam(team)
    suspend fun deleteTeam(team: TeamEntity) = dao.deleteTeam(team)

    suspend fun insertPlayer(player: PlayerEntity): Long = dao.insertPlayer(player)
    suspend fun deletePlayer(player: PlayerEntity) = dao.deletePlayer(player)

    suspend fun createMatch(match: MatchEntity, players: List<MatchPlayerEntity>): Long {
        val matchId = dao.insertMatch(match)
        dao.insertMatchPlayers(players.map { it.copy(matchId = matchId) })
        return matchId
    }

    suspend fun getMatchById(matchId: Long): MatchEntity? = dao.getMatchById(matchId)
    suspend fun getMatchPlayers(matchId: Long): List<MatchPlayerEntity> = dao.getMatchPlayers(matchId)
    suspend fun getPointEvents(matchId: Long): List<PointEventEntity> = dao.getPointEvents(matchId)
    suspend fun getMatchIncidents(matchId: Long): List<MatchIncidentEntity> = dao.getMatchIncidents(matchId)
    suspend fun getMatchFouls(matchId: Long): List<MatchFoulEntity> = dao.getMatchFouls(matchId)

    suspend fun updateMatch(match: MatchEntity) = dao.updateMatch(match)
    suspend fun deleteMatch(match: MatchEntity) = dao.deleteMatch(match)

    suspend fun insertPointEvent(event: PointEventEntity): Long = dao.insertPointEvent(event)
    suspend fun deletePointEvent(event: PointEventEntity) = dao.deletePointEvent(event)

    suspend fun insertMatchIncident(incident: MatchIncidentEntity): Long = dao.insertMatchIncident(incident)

    suspend fun insertMatchFoul(foul: MatchFoulEntity): Long = dao.insertMatchFoul(foul)
    suspend fun updateMatchFoul(foul: MatchFoulEntity) = dao.updateMatchFoul(foul)
    suspend fun deleteMatchFoul(foul: MatchFoulEntity) = dao.deleteMatchFoul(foul)
}
