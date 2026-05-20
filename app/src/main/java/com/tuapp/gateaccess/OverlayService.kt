package com.tuapp.gateaccess
import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.Button
import android.widget.TextView
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
class OverlayService : Service() {
    companion object {
        const val ACTION_SHOW = "SHOW_OVERLAY"
        const val ACTION_HIDE = "HIDE_OVERLAY"
        const val EXTRA_NUMBER = "incoming_number"
        private const val CHANNEL_ID = "gate_access_channel"
        private const val NOTIF_ID = 1001
        private const val DTMF_DURATION_MS = 200
        private const val DTMF_PAUSE_MS = 100
    }
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SHOW -> {
                startForeground(NOTIF_ID, buildNotification())
                showOverlay(intent.getStringExtra(EXTRA_NUMBER) ?: "")
            }
            ACTION_HIDE -> { removeOverlay(); stopSelf() }
        }
        return START_NOT_STICKY
    }
    private fun showOverlay(number: String) {
        if (overlayView != null) return
        overlayView = LayoutInflater.from(this).inflate(R.layout.overlay_hud, null)
        overlayView?.findViewById<TextView>(R.id.tvNumber)?.text = number
        overlayView?.findViewById<Button>(R.id.btnOpenGate)?.setOnClickListener {
            it.isEnabled = false
            (it as Button).text = "Enviando..."
            serviceScope.launch {
                sendDtmfSequence("9#")
                delay(500)
                removeOverlay(); stopSelf()
            }
        }
        overlayView?.findViewById<Button>(R.id.btnDismiss)?.setOnClickListener { removeOverlay(); stopSelf() }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = 120 }
        windowManager?.addView(overlayView, params)
    }
    private fun removeOverlay() {
        overlayView?.let { try { windowManager?.removeView(it) } catch (e: Exception) {} ; overlayView = null }
    }
    private suspend fun sendDtmfSequence(digits: String) = withContext(Dispatchers.IO) {
        val toneGen = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 100)
        try {
            for (digit in digits) {
                val t = when (digit) {
                    '0' -> ToneGenerator.TONE_DTMF_0; '1' -> ToneGenerator.TONE_DTMF_1
                    '2' -> ToneGenerator.TONE_DTMF_2; '3' -> ToneGenerator.TONE_DTMF_3
                    '4' -> ToneGenerator.TONE_DTMF_4; '5' -> ToneGenerator.TONE_DTMF_5
                    '6' -> ToneGenerator.TONE_DTMF_6; '7' -> ToneGenerator.TONE_DTMF_7
                    '8' -> ToneGenerator.TONE_DTMF_8; '9' -> ToneGenerator.TONE_DTMF_9
                    '*' -> ToneGenerator.TONE_DTMF_S; '#' -> ToneGenerator.TONE_DTMF_P
                    else -> -1
                }
                if (t != -1) { toneGen.startTone(t, DTMF_DURATION_MS); delay((DTMF_DURATION_MS + DTMF_PAUSE_MS).toLong()); toneGen.stopTone() }
            }
        } finally { toneGen.release() }
    }
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Gate Access", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }
    private fun buildNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setContentTitle("Gate Access activo").setContentText("Monitoreando llamadas")
        .setSmallIcon(android.R.drawable.ic_menu_call).setOngoing(true).build()
    override fun onDestroy() { serviceScope.cancel(); removeOverlay(); super.onDestroy() }
}
