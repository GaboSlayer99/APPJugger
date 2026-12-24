package com.jugger.app

import android.app.Application
import com.jugger.app.data.local.JuggerDatabase
import com.jugger.app.data.repository.JuggerRepository

class JuggerApplication : Application() {
    val database: JuggerDatabase by lazy { JuggerDatabase.getInstance(this) }
    val repository: JuggerRepository by lazy { JuggerRepository(database.juggerDao()) }
}
