package com.droidc.agent

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.droidc.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Foreground process supervisor — ground for Phase 5's Bionic runtime.
 * Hosts the on-device agent engine with a partial wake lock and a persistent
 * low-importance notification, exactly the opencode-android pattern.
 *
 * Phase 3 scope: lifecycle, notification, wake lock, engine launch path, and
 * a health-probe loop that publishes into [EngineRuntime]. The engine binary
 * itself ships with the Bionic userspace in Phase 5; until then
 * [launchEngineIfPresent] finds no binary and simply logs, the probe reports
 * the loopback endpoint offline, and the app keeps running on the mock
 * backend with zero user-visible change.
 */
class EngineSupervisorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var wakeLock: PowerManager.WakeLock? = null
    private var process: Process? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
        wakeLock = (getSystemService(POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "droidcode:engine")
            .also { it.acquire(WAKE_LOCK_TIMEOUT_MS) }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch { supervise() }
        return START_STICKY
    }

    override fun onDestroy() {
        process?.destroy()
        wakeLock?.takeIf { it.isHeld }?.release()
        scope.cancel()
        EngineRuntime.reportOffline()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * Supervision loop: launch the engine if bundled, then keep probing the
     * loopback endpoint so the whole app knows engine health.
     */
    private suspend fun supervise() {
        launchEngineIfPresent()
        while (isActive) {
            EngineRuntime.report(probeEngine(), ENGINE_PORT)
            delay(PROBE_INTERVAL_MS)
        }
    }

    /**
     * Launch path for the bundled engine. When Phase 5 ships the Bionic
     * userspace, the `opencode` binary lands at filesDir/usr/bin and this
     * starts it in --service mode (HTTP server on loopback). Until then it
     * is a logged no-op.
     */
    private fun launchEngineIfPresent() {
        val binary = File(filesDir, "usr/bin/opencode")
        if (!binary.exists()) {
            Log.i(TAG, "engine binary not bundled yet — Phase 5 ships the Bionic userspace")
            return
        }
        try {
            binary.setExecutable(true)
            process = ProcessBuilder(
                binary.absolutePath,
                "serve", "--service",
                "--port", ENGINE_PORT.toString(),
            )
                .directory(filesDir)
                .redirectErrorStream(true)
                .start()
            Log.i(TAG, "engine launched on port $ENGINE_PORT")
        } catch (e: Exception) {
            Log.w(TAG, "engine launch failed: " + e.message)
        }
    }

    /** GET /app on the loopback engine — liveness probe. */
    private fun probeEngine(): Boolean = try {
        val conn = URL("http://127.0.0.1:$ENGINE_PORT/app").openConnection() as HttpURLConnection
        conn.connectTimeout = 1500
        val online = conn.responseCode in 200..299
        conn.disconnect()
        online
    } catch (e: Exception) {
        false
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "Agent engine", NotificationManager.IMPORTANCE_MIN)
        channel.description = "On-device coding agent runtime"
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification =
        Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.engine_notification_title))
            .setContentText(getString(R.string.engine_notification_text))
            .setOngoing(true)
            .build()

    companion object {
        private const val TAG = "EngineSupervisor"
        private const val CHANNEL_ID = "droidcode_engine"
        private const val NOTIFICATION_ID = 12
        private const val PROBE_INTERVAL_MS = 5_000L
        private const val WAKE_LOCK_TIMEOUT_MS = 6L * 60L * 60L * 1000L

        /** Default loopback port of the opencode engine. */
        const val ENGINE_PORT = 4096

        fun start(context: Context) {
            context.startForegroundService(Intent(context, EngineSupervisorService::class.java))
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, EngineSupervisorService::class.java))
        }
    }
}
