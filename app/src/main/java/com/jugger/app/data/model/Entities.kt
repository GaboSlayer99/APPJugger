package com.jugger.app.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object TeamSide {
    const val A = "A"
    const val B = "B"
}

object MatchStatus {
    const val IN_PROGRESS = "IN_PROGRESS"
    const val FINISHED = "FINISHED"
}

@Entity(tableName = "teams")
data class TeamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorHex: Long = 0xFFE53935L
)

@Entity(
    tableName = "players",
    foreignKeys = [
        ForeignKey(
            entity = TeamEntity::class,
            parentColumns = ["id"],
            childColumns = ["teamId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("teamId")]
)
data class PlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val teamId: Long,
    val name: String,
    val number: String = "",
    val role: String = "Jugador"
)

@Entity(tableName = "matches")
data class MatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "Partido de Jugger",
    val createdAt: Long = System.currentTimeMillis(),
    val teamAId: Long,
    val teamBId: Long,
    val teamAName: String,
    val teamBName: String,
    val teamAColorHex: Long,
    val teamBColorHex: Long,
    val stoneIntervalMs: Long = 1500L,
    val stonesPerHalf: Int = 100,
    val pauseOnScore: Boolean = true,
    val currentHalf: Int = 1,
    val currentStone: Int = 0,
    val totalStonesPlayed: Int = 0,
    val teamAScore: Int = 0,
    val teamBScore: Int = 0,
    val status: String = MatchStatus.IN_PROGRESS,
    val teamACaptainSignaturePath: String = "",
    val teamBCaptainSignaturePath: String = "",
    val teamAValidated: Boolean = false,
    val teamBValidated: Boolean = false
)

@Entity(
    tableName = "match_players",
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId")]
)
data class MatchPlayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val playerName: String,
    val playerNumber: String = "",
    val playerRole: String = "Jugador",
    val teamSide: String
)

@Entity(
    tableName = "point_events",
    foreignKeys = [
        ForeignKey(
            entity = MatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["matchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("matchId")]
)
data class PointEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val teamSide: String,
    val half: Int,
    val stoneNumber: Int,
    val stonesSinceLastPoint: Int,
    val teamAScoreAfter: Int,
    val teamBScoreAfter: Int,
    val timestamp: Long = System.currentTimeMillis()
)
