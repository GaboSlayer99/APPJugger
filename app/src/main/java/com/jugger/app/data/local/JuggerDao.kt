package com.jugger.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchIncidentEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JuggerDao {

    // Teams
    @Query("SELECT * FROM teams ORDER BY name ASC")
    fun observeTeams(): Flow<List<TeamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTeam(team: TeamEntity): Long

    @Update
    suspend fun updateTeam(team: TeamEntity)

    @Delete
    suspend fun deleteTeam(team: TeamEntity)

    // Players
    @Query("SELECT * FROM players ORDER BY name ASC")
    fun observeAllPlayers(): Flow<List<PlayerEntity>>

    @Query("SELECT * FROM players WHERE teamId = :teamId ORDER BY name ASC")
    fun observePlayersByTeam(teamId: Long): Flow<List<PlayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlayer(player: PlayerEntity): Long

    @Delete
    suspend fun deletePlayer(player: PlayerEntity)

    // Matches
    @Query("SELECT * FROM matches ORDER BY createdAt DESC")
    fun observeMatches(): Flow<List<MatchEntity>>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    fun observeMatch(matchId: Long): Flow<MatchEntity?>

    @Query("SELECT * FROM matches WHERE id = :matchId")
    suspend fun getMatchById(matchId: Long): MatchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatch(match: MatchEntity): Long

    @Update
    suspend fun updateMatch(match: MatchEntity)

    @Delete
    suspend fun deleteMatch(match: MatchEntity)

    // Match players
    @Query("SELECT * FROM match_players WHERE matchId = :matchId ORDER BY teamSide ASC, playerName ASC")
    fun observeMatchPlayers(matchId: Long): Flow<List<MatchPlayerEntity>>

    @Query("SELECT * FROM match_players WHERE matchId = :matchId ORDER BY teamSide ASC, playerName ASC")
    suspend fun getMatchPlayers(matchId: Long): List<MatchPlayerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchPlayers(players: List<MatchPlayerEntity>)

    // Point events
    @Query("SELECT * FROM point_events WHERE matchId = :matchId ORDER BY id ASC")
    fun observePointEvents(matchId: Long): Flow<List<PointEventEntity>>

    @Query("SELECT * FROM point_events WHERE matchId = :matchId ORDER BY id ASC")
    suspend fun getPointEvents(matchId: Long): List<PointEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPointEvent(event: PointEventEntity): Long

    @Delete
    suspend fun deletePointEvent(event: PointEventEntity)

    // Match incidents (annulled points, 20-stone reorganization timeouts)
    @Query("SELECT * FROM match_incidents WHERE matchId = :matchId ORDER BY id ASC")
    fun observeMatchIncidents(matchId: Long): Flow<List<MatchIncidentEntity>>

    @Query("SELECT * FROM match_incidents WHERE matchId = :matchId ORDER BY id ASC")
    suspend fun getMatchIncidents(matchId: Long): List<MatchIncidentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchIncident(incident: MatchIncidentEntity): Long

    // Match fouls (Manual Oficial de Arbitraje Jugger Colombia 2025)
    @Query("SELECT * FROM match_fouls WHERE matchId = :matchId ORDER BY id ASC")
    fun observeMatchFouls(matchId: Long): Flow<List<MatchFoulEntity>>

    @Query("SELECT * FROM match_fouls WHERE matchId = :matchId ORDER BY id ASC")
    suspend fun getMatchFouls(matchId: Long): List<MatchFoulEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMatchFoul(foul: MatchFoulEntity): Long

    @Update
    suspend fun updateMatchFoul(foul: MatchFoulEntity)

    @Delete
    suspend fun deleteMatchFoul(foul: MatchFoulEntity)
}
