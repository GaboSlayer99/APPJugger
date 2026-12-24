package com.jugger.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jugger.app.data.model.MatchEntity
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
        PointEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JuggerDatabase : RoomDatabase() {
    abstract fun juggerDao(): JuggerDao

    companion object {
        @Volatile
        private var INSTANCE: JuggerDatabase? = null

        fun getInstance(context: Context): JuggerDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    JuggerDatabase::class.java,
                    "jugger_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
