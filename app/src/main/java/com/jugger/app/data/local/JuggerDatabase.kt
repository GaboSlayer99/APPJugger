package com.jugger.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jugger.app.data.model.MatchEntity
import com.jugger.app.data.model.MatchFoulEntity
import com.jugger.app.data.model.MatchIncidentEntity
import com.jugger.app.data.model.MatchPlayerEntity
import com.jugger.app.data.model.PlayerEntity
import com.jugger.app.data.model.PointEventEntity
import com.jugger.app.data.model.TeamEntity

@Database(
    entities = [
        TeamEntity::class,
        PlayerEntity::class,
        MatchEntity::class,
        MatchPlayerEntity::class,
        PointEventEntity::class,
        MatchIncidentEntity::class,
        MatchFoulEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class JuggerDatabase : RoomDatabase() {
    abstract fun juggerDao(): JuggerDao

    companion object {
        @Volatile
        private var INSTANCE: JuggerDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `match_incidents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `matchId` INTEGER NOT NULL,
                        `type` TEXT NOT NULL,
                        `teamSide` TEXT NOT NULL,
                        `half` INTEGER NOT NULL,
                        `stoneAtEvent` INTEGER NOT NULL,
                        `restoredToStone` INTEGER NOT NULL,
                        `stonesRestored` INTEGER NOT NULL,
                        `details` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        FOREIGN KEY(`matchId`) REFERENCES `matches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_match_incidents_matchId` ON `match_incidents` (`matchId`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `match_fouls` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `matchId` INTEGER NOT NULL,
                        `severity` TEXT NOT NULL,
                        `teamSide` TEXT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `playerNumber` TEXT NOT NULL,
                        `playerRole` TEXT NOT NULL,
                        `half` INTEGER NOT NULL,
                        `stoneNumber` INTEGER NOT NULL,
                        `gamePhase` TEXT NOT NULL,
                        `refereeRole` TEXT NOT NULL,
                        `refereeName` TEXT NOT NULL,
                        `summary` TEXT NOT NULL,
                        `actionTaken` TEXT NOT NULL,
                        `hasVideo` INTEGER NOT NULL,
                        `hasPhoto` INTEGER NOT NULL,
                        `witnesses` TEXT NOT NULL,
                        `observations` TEXT NOT NULL,
                        `sentToCommittee` INTEGER NOT NULL,
                        `suspensionRoundsTotal` INTEGER NOT NULL,
                        `suspensionRoundsRemaining` INTEGER NOT NULL,
                        `isExpelled` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        FOREIGN KEY(`matchId`) REFERENCES `matches`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_match_fouls_matchId` ON `match_fouls` (`matchId`)"
                )
            }
        }

        fun getInstance(context: Context): JuggerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JuggerDatabase::class.java,
                    "jugger_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
