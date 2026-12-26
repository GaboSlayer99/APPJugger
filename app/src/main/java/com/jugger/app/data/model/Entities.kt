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

object IncidentType {
    const val POINT_ANNULLED = "POINT_ANNULLED"
    const val PLAY_REPEATED = "PLAY_REPEATED"
    const val TIMEOUT_REQUESTED = "TIMEOUT_REQUESTED"
}

object FoulSeverity {
    const val WARNING = "WARNING"   // Llamado de atención
    const val MINOR = "MINOR"       // Falta leve (8 piedras arrodillado)
    const val MEDIUM = "MEDIUM"     // Falta media (suspensión 3 rondas)
    const val SEVERE = "SEVERE"     // Falta grave (expulsión inmediata)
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

@Entity(
    tableName = "match_incidents",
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
data class MatchIncidentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val type: String,
    val teamSide: String,
    val half: Int,
    val stoneAtEvent: Int,
    val restoredToStone: Int = 0,
    val stonesRestored: Int = 0,
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "match_fouls",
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
data class MatchFoulEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val matchId: Long,
    val severity: String, // FoulSeverity
    val teamSide: String, // TeamSide.A or TeamSide.B
    val playerName: String,
    val playerNumber: String = "",
    val playerRole: String = "",
    val half: Int,
    val stoneNumber: Int,
    val gamePhase: String = "",
    val refereeRole: String = "AC",
    val refereeName: String = "",
    val summary: String,
    val actionTaken: String,
    val hasVideo: Boolean = false,
    val hasPhoto: Boolean = false,
    val witnesses: String = "",
    val observations: String = "",
    val sentToCommittee: Boolean = false,
    val suspensionRoundsTotal: Int = 0,
    val suspensionRoundsRemaining: Int = 0,
    val isExpelled: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
