package com.jugger.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.jugger.app.MainActivity
import com.jugger.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StoneTimerState(
    val matchId: Long = 0L,
    val isRunning: Boolean = false,
    val currentHalf: Int = 1,
    val currentStone: Int = 0,
    val totalStonesPlayed: Int = 0,
    val stonesPerHalf: Int = 100,
    val stoneIntervalMs: Long = 1500L,
    val halfCompleted: Boolean = false,
    val isTimeoutActive: Boolean = false,
    val isTimeoutRunning: Boolean = false,
    val timeoutStone: Int = 0,
    val timeoutLimit: Int = 20,
    val timeoutCompleted: Boolean = false,
    val timeoutRequestedBy: String = ""
)

class StoneTimerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var timerJob: Job? = null
    private var timeoutJob: Job? = null
    private lateinit var audioPlayer: StoneAudioPlayer
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        audioPlayer = StoneAudioPlayer(this)
        createNotificationChannel()
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "APPJugger::StoneTimerWakeLock"
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CONFIGURE -> {
                val matchId = intent.getLongExtra(EXTRA_MATCH_ID, 0L)
                val intervalMs = intent.getLongExtra(EXTRA_INTERVAL_MS, 1500L)
                val stonesPerHalf = intent.getIntExtra(EXTRA_STONES_PER_HALF, 100)
                val currentHalf = intent.getIntExtra(EXTRA_CURRENT_HALF, 1)
                val currentStone = intent.getIntExtra(EXTRA_CURRENT_STONE, 0)
                val totalStones = intent.getIntExtra(EXTRA_TOTAL_STONES, 0)
                pauseTimerInternal()
                stopTimeoutInternal()
                _state.value = StoneTimerState(
                    matchId = matchId,
                    isRunning = false,
                    currentHalf = currentHalf,
                    currentStone = currentStone,
                    totalStonesPlayed = totalStones,
                    stonesPerHalf = stonesPerHalf,
                    stoneIntervalMs = intervalMs,
                    halfCompleted = currentHalf <= 2 && currentStone >= stonesPerHalf
                )
                startForeground(NOTIFICATION_ID, buildNotification())
            }

            ACTION_START -> {
                if (!_state.value.isTimeoutActive) {
                    startForeground(NOTIFICATION_ID, buildNotification())
                    startTimerInternal()
                }
            }

            ACTION_PAUSE -> {
                pauseTimerInternal()
                updateNotification()
            }

            ACTION_TOGGLE -> {
                val s = _state.value
                if (s.isTimeoutActive) {
                    if (s.isTimeoutRunning) {
                        pauseTimeoutInternal()
                    } else if (!s.timeoutCompleted) {
                        startForeground(NOTIFICATION_ID, buildNotification())
                        runTimeoutLoop()
                    }
                } else {
                    if (s.isRunning) {
                        pauseTimerInternal()
                    } else {
                        startForeground(NOTIFICATION_ID, buildNotification())
                        startTimerInternal()
                    }
                }
                updateNotification()
            }

            ACTION_ADJUST_STONE -> {
                if (!_state.value.isTimeoutActive) {
                    val delta = intent.getIntExtra(EXTRA_DELTA, 0)
                    _state.update { s ->
                        val updatedStone = (s.currentStone + delta).coerceAtLeast(0)
                        val updatedTotal = (s.totalStonesPlayed + delta).coerceAtLeast(0)
                        val completed = s.currentHalf <= 2 && updatedStone >= s.stonesPerHalf
                        s.copy(
                            currentStone = updatedStone,
                            totalStonesPlayed = updatedTotal,
                            halfCompleted = completed
                        )
                    }
                    updateNotification()
                }
            }

            ACTION_RESTORE_STATE -> {
                val restoredHalf = intent.getIntExtra(EXTRA_CURRENT_HALF, _state.value.currentHalf)
                val restoredStone = intent.getIntExtra(EXTRA_CURRENT_STONE, _state.value.currentStone)
                val restoredTotal = intent.getIntExtra(EXTRA_TOTAL_STONES, _state.value.totalStonesPlayed)
                pauseTimerInternal()
                _state.update { s ->
                    s.copy(
                        isRunning = false,
                        currentHalf = restoredHalf,
                        currentStone = restoredStone.coerceAtLeast(0),
                        totalStonesPlayed = restoredTotal.coerceAtLeast(0),
                        halfCompleted = restoredHalf <= 2 && restoredStone >= s.stonesPerHalf
                    )
                }
                updateNotification()
            }

            ACTION_NEXT_HALF -> {
                if (!_state.value.isTimeoutActive) {
                    pauseTimerInternal()
                    _state.update { s ->
                        s.copy(
                            currentHalf = s.currentHalf + 1,
                            currentStone = 0,
                            halfCompleted = false,
                            isRunning = false
                        )
                    }
                    updateNotification()
                }
            }

            ACTION_START_TIMEOUT -> {
                val limit = intent.getIntExtra(EXTRA_TIMEOUT_LIMIT, 20).coerceAtLeast(1)
                val requestedBy = intent.getStringExtra(EXTRA_TIMEOUT_REQUESTED_BY) ?: ""
                pauseTimerInternal()
                timeoutJob?.cancel()
                timeoutJob = null
                _state.update { s ->
                    s.copy(
                        isRunning = false,
                        isTimeoutActive = true,
                        isTimeoutRunning = false,
                        timeoutStone = 0,
                        timeoutLimit = limit,
                        timeoutCompleted = false,
                        timeoutRequestedBy = requestedBy
                    )
                }
                startForeground(NOTIFICATION_ID, buildNotification())
                runTimeoutLoop()
            }

            ACTION_PAUSE_TIMEOUT -> {
                pauseTimeoutInternal()
                updateNotification()
            }

            ACTION_RESUME_TIMEOUT -> {
                val s = _state.value
                if (s.isTimeoutActive && !s.timeoutCompleted && !s.isTimeoutRunning) {
                    startForeground(NOTIFICATION_ID, buildNotification())
                    runTimeoutLoop()
                }
            }

            ACTION_FINISH_TIMEOUT -> {
                stopTimeoutInternal()
                updateNotification()
            }

            ACTION_STOP_SERVICE -> {
                pauseTimerInternal()
                stopTimeoutInternal()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
        return START_STICKY
    }

    private fun startTimerInternal() {
        val current = _state.value
        if (current.isRunning || current.isTimeoutActive) return
        if (current.currentHalf <= 2 && current.currentStone >= current.stonesPerHalf) {
            return
        }

        acquireWakeLock()
        _state.update { it.copy(isRunning = true, halfCompleted = false) }
        updateNotification()

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var nextTickAt = SystemClock.elapsedRealtime() + _state.value.stoneIntervalMs
            while (isActive && _state.value.isRunning) {
                val now = SystemClock.elapsedRealtime()
                val sleepMs = nextTickAt - now
                if (sleepMs > 0) {
                    delay(sleepMs)
                }
                if (!isActive || !_state.value.isRunning) break

                val snapshot = _state.value
                val nextStone = snapshot.currentStone + 1
                val nextTotal = snapshot.totalStonesPlayed + 1
                val isRegularHalf = snapshot.currentHalf <= 2
                val reachedHalfLimit = isRegularHalf && nextStone >= snapshot.stonesPerHalf

                when {
                    reachedHalfLimit -> audioPlayer.playHalfEnd()
                    isRegularHalf && nextStone >= (snapshot.stonesPerHalf - 4) -> audioPlayer.playWarningBeep()
                    else -> audioPlayer.playStoneBeep()
                }

                _state.update {
                    it.copy(
                        currentStone = nextStone,
                        totalStonesPlayed = nextTotal,
                        isRunning = !reachedHalfLimit,
                        halfCompleted = reachedHalfLimit
                    )
                }
                updateNotification()

                if (reachedHalfLimit) {
                    releaseWakeLock()
                    break
                }

                nextTickAt += _state.value.stoneIntervalMs
                val afterTick = SystemClock.elapsedRealtime()
                if (nextTickAt < afterTick) {
                    nextTickAt = afterTick + _state.value.stoneIntervalMs
                }
            }
        }
    }

    private fun pauseTimerInternal() {
        timerJob?.cancel()
        timerJob = null
        _state.update { it.copy(isRunning = false) }
        if (!_state.value.isTimeoutRunning) {
            releaseWakeLock()
        }
    }

    private fun runTimeoutLoop() {
        val current = _state.value
        if (!current.isTimeoutActive || current.isTimeoutRunning || current.timeoutCompleted) return

        acquireWakeLock()
        _state.update { it.copy(isTimeoutRunning = true) }
        updateNotification()

        timeoutJob?.cancel()
        timeoutJob = serviceScope.launch {
            var nextTickAt = SystemClock.elapsedRealtime() + _state.value.stoneIntervalMs
            while (isActive && _state.value.isTimeoutRunning) {
                val now = SystemClock.elapsedRealtime()
                val sleepMs = nextTickAt - now
                if (sleepMs > 0) {
                    delay(sleepMs)
                }
                if (!isActive || !_state.value.isTimeoutRunning) break

                val snapshot = _state.value
                val nextTimeoutStone = snapshot.timeoutStone + 1
                val reachedLimit = nextTimeoutStone >= snapshot.timeoutLimit

                when {
                    reachedLimit -> audioPlayer.playHalfEnd()
                    nextTimeoutStone >= (snapshot.timeoutLimit - 4) -> audioPlayer.playWarningBeep()
                    else -> audioPlayer.playStoneBeep()
                }

                _state.update {
                    it.copy(
                        timeoutStone = nextTimeoutStone,
                        isTimeoutRunning = !reachedLimit,
                        timeoutCompleted = reachedLimit
                    )
                }
                updateNotification()

                if (reachedLimit) {
                    releaseWakeLock()
                    break
                }

                nextTickAt += _state.value.stoneIntervalMs
                val afterTick = SystemClock.elapsedRealtime()
                if (nextTickAt < afterTick) {
                    nextTickAt = afterTick + _state.value.stoneIntervalMs
                }
            }
        }
    }

    private fun pauseTimeoutInternal() {
        timeoutJob?.cancel()
        timeoutJob = null
        _state.update { it.copy(isTimeoutRunning = false) }
        if (!_state.value.isRunning) {
            releaseWakeLock()
        }
    }

    private fun stopTimeoutInternal() {
        timeoutJob?.cancel()
        timeoutJob = null
        _state.update {
            it.copy(
                isTimeoutActive = false,
                isTimeoutRunning = false,
                timeoutStone = 0,
                timeoutCompleted = false,
                timeoutRequestedBy = ""
            )
        }
        if (!_state.value.isRunning) {
            releaseWakeLock()
        }
    }

    private fun acquireWakeLock() {
        wakeLock?.let {
            if (!it.isHeld) {
                it.acquire(2 * 60 * 60 * 1000L) // up to 2 hours max
            }
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) {
                it.release()
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Contador de Piedras Jugger",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Mantiene activo el contador de piedras y el audio durante el partido"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val s = _state.value
        val halfLabel = when (s.currentHalf) {
            1 -> "1.ª Mitad"
            2 -> "2.ª Mitad"
            else -> "Prórroga"
        }

        val title: String
        val contentText: String
        val isOngoing: Boolean
        val toggleLabel: String

        if (s.isTimeoutActive) {
            val teamSuffix = if (s.timeoutRequestedBy.isNotBlank()) " — ${s.timeoutRequestedBy}" else ""
            title = "Reorganización$teamSuffix"
            val statusStr = when {
                s.timeoutCompleted -> "Completado"
                s.isTimeoutRunning -> "En curso"
                else -> "Pausado"
            }
            contentText = "Tiempo fuera: ${s.timeoutStone} / ${s.timeoutLimit} ($statusStr) • Partido pausado en P.${s.currentStone}"
            isOngoing = s.isTimeoutRunning
            toggleLabel = if (s.isTimeoutRunning) "Pausar" else "Reanudar"
        } else {
            val stoneLabel = if (s.currentHalf <= 2) {
                "Piedra ${s.currentStone} / ${s.stonesPerHalf}"
            } else {
                "Piedra ${s.currentStone}"
            }
            title = "Jugger — $halfLabel"
            contentText = "$stoneLabel (${if (s.isRunning) "En curso" else "Pausado"})"
            isOngoing = s.isRunning
            toggleLabel = if (s.isRunning) "Pausar" else "Reanudar"
        }

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val toggleIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StoneTimerService::class.java).apply { action = ACTION_TOGGLE },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(contentText)
            .setOngoing(isOngoing)
            .setContentIntent(openAppIntent)

        if (!(s.isTimeoutActive && s.timeoutCompleted)) {
            builder.addAction(0, toggleLabel, toggleIntent)
        }

        return builder.build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    override fun onDestroy() {
        pauseTimerInternal()
        stopTimeoutInternal()
        audioPlayer.release()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "jugger_stone_timer_channel"
        private const val NOTIFICATION_ID = 1001

        const val ACTION_CONFIGURE = "com.jugger.app.action.CONFIGURE"
        const val ACTION_START = "com.jugger.app.action.START"
        const val ACTION_PAUSE = "com.jugger.app.action.PAUSE"
        const val ACTION_TOGGLE = "com.jugger.app.action.TOGGLE"
        const val ACTION_ADJUST_STONE = "com.jugger.app.action.ADJUST_STONE"
        const val ACTION_RESTORE_STATE = "com.jugger.app.action.RESTORE_STATE"
        const val ACTION_NEXT_HALF = "com.jugger.app.action.NEXT_HALF"
        const val ACTION_START_TIMEOUT = "com.jugger.app.action.START_TIMEOUT"
        const val ACTION_PAUSE_TIMEOUT = "com.jugger.app.action.PAUSE_TIMEOUT"
        const val ACTION_RESUME_TIMEOUT = "com.jugger.app.action.RESUME_TIMEOUT"
        const val ACTION_FINISH_TIMEOUT = "com.jugger.app.action.FINISH_TIMEOUT"
        const val ACTION_STOP_SERVICE = "com.jugger.app.action.STOP_SERVICE"

        const val EXTRA_MATCH_ID = "extra_match_id"
        const val EXTRA_INTERVAL_MS = "extra_interval_ms"
        const val EXTRA_STONES_PER_HALF = "extra_stones_per_half"
        const val EXTRA_CURRENT_HALF = "extra_current_half"
        const val EXTRA_CURRENT_STONE = "extra_current_stone"
        const val EXTRA_TOTAL_STONES = "extra_total_stones"
        const val EXTRA_DELTA = "extra_delta"
        const val EXTRA_TIMEOUT_LIMIT = "extra_timeout_limit"
        const val EXTRA_TIMEOUT_REQUESTED_BY = "extra_timeout_requested_by"

        private val _state = MutableStateFlow(StoneTimerState())
        val state: StateFlow<StoneTimerState> = _state.asStateFlow()

        fun configure(
            context: Context,
            matchId: Long,
            intervalMs: Long,
            stonesPerHalf: Int,
            currentHalf: Int,
            currentStone: Int,
            totalStonesPlayed: Int
        ) {
            val intent = Intent(context, StoneTimerService::class.java).apply {
                action = ACTION_CONFIGURE
                putExtra(EXTRA_MATCH_ID, matchId)
                putExtra(EXTRA_INTERVAL_MS, intervalMs)
                putExtra(EXTRA_STONES_PER_HALF, stonesPerHalf)
                putExtra(EXTRA_CURRENT_HALF, currentHalf)
                putExtra(EXTRA_CURRENT_STONE, currentStone)
                putExtra(EXTRA_TOTAL_STONES, totalStonesPlayed)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun start(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_START }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_PAUSE }
            context.startService(intent)
        }

        fun adjustStone(context: Context, delta: Int) {
            val intent = Intent(context, StoneTimerService::class.java).apply {
                action = ACTION_ADJUST_STONE
                putExtra(EXTRA_DELTA, delta)
            }
            context.startService(intent)
        }

        fun restoreState(
            context: Context,
            currentHalf: Int,
            currentStone: Int,
            totalStonesPlayed: Int
        ) {
            val intent = Intent(context, StoneTimerService::class.java).apply {
                action = ACTION_RESTORE_STATE
                putExtra(EXTRA_CURRENT_HALF, currentHalf)
                putExtra(EXTRA_CURRENT_STONE, currentStone)
                putExtra(EXTRA_TOTAL_STONES, totalStonesPlayed)
            }
            context.startService(intent)
        }

        fun nextHalf(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_NEXT_HALF }
            context.startService(intent)
        }

        fun startTimeout(context: Context, limit: Int = 20, requestedBy: String = "") {
            val intent = Intent(context, StoneTimerService::class.java).apply {
                action = ACTION_START_TIMEOUT
                putExtra(EXTRA_TIMEOUT_LIMIT, limit)
                putExtra(EXTRA_TIMEOUT_REQUESTED_BY, requestedBy)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pauseTimeout(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_PAUSE_TIMEOUT }
            context.startService(intent)
        }

        fun resumeTimeout(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_RESUME_TIMEOUT }
            ContextCompat.startForegroundService(context, intent)
        }

        fun finishTimeout(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_FINISH_TIMEOUT }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, StoneTimerService::class.java).apply { action = ACTION_STOP_SERVICE }
            context.startService(intent)
        }
    }
}
