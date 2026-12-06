package com.eavisionlabs.vckodpaneli.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.eavisionlabs.vckodpaneli.R
import com.eavisionlabs.vckodpaneli.ime.ImeBridge
import com.eavisionlabs.vckodpaneli.ui.main.MainActivity
import kotlin.math.abs

/**
 * Oyunun üstünde duran küçük "VC" düğmesi. Odak almaz (FLAG_NOT_FOCUSABLE),
 * böylece oyun penceresi odakta kalır ve klavye paneli oyuna bağlı açılır.
 */
class FloatingButtonService : Service() {

    private var windowManager: WindowManager? = null
    private var bubble: View? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startInForeground()
        if (Settings.canDrawOverlays(this)) addBubble()
        running = true
        return START_STICKY
    }

    private fun startInForeground() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW)
        )
        val openIntent = PendingIntent.getBroadcast(
            this, 1, Intent(this, PanelActionReceiver::class.java).setAction(PanelActionReceiver.ACTION_OPEN),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stopIntent = PendingIntent.getService(
            this, 2, Intent(this, FloatingButtonService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val appIntent = PendingIntent.getActivity(
            this, 3, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(appIntent)
            .setOngoing(true)
            .setColor(0xFF22F1E3.toInt())
            .addAction(0, getString(R.string.notif_action_open), openIntent)
            .addAction(0, getString(R.string.notif_action_stop), stopIntent)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIF_ID, notification, type)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun addBubble() {
        if (bubble != null) return
        val wm = getSystemService(WindowManager::class.java)
        windowManager = wm
        val density = resources.displayMetrics.density
        val sizePx = (56 * density).toInt()

        val view = TextView(this).apply {
            text = "VC"
            setTextColor(Color.parseColor("#22F1E3"))
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            contentDescription = "Hile panelini aç"
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E60A0F24"))
                setStroke((3 * density).toInt(), Color.parseColor("#FF3EA5"))
            }
            alpha = 0.9f
        }

        val params = WindowManager.LayoutParams(
            sizePx, sizePx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (12 * density).toInt()
            y = (90 * density).toInt()
        }

        var downX = 0f
        var downY = 0f
        var startX = 0
        var startY = 0
        var dragging = false
        val slop = 10 * density
        view.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = e.rawX; downY = e.rawY
                    startX = params.x; startY = params.y
                    dragging = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX
                    val dy = e.rawY - downY
                    if (!dragging && (abs(dx) > slop || abs(dy) > slop)) dragging = true
                    if (dragging) {
                        params.x = startX + dx.toInt()
                        params.y = startY + dy.toInt()
                        wm.updateViewLayout(v, params)
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!dragging) openPanel(this)
                    true
                }
                else -> false
            }
        }
        view.visibility = if (bubbleVisible) View.VISIBLE else View.GONE
        wm.addView(view, params)
        bubble = view
        instance = this
    }

    override fun onDestroy() {
        bubble?.let { runCatching { windowManager?.removeView(it) } }
        bubble = null
        if (instance === this) instance = null
        running = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.eavisionlabs.vckodpaneli.STOP_BUBBLE"
        private const val CHANNEL_ID = "oyun_kisayol"
        private const val NOTIF_ID = 42

        @Volatile
        var running: Boolean = false
            private set

        @Volatile
        private var instance: FloatingButtonService? = null
        private var bubbleVisible = true

        /** Ana uygulama öndeyken düğme içeriğin üstünü kapatmasın. */
        fun setBubbleVisible(visible: Boolean) {
            bubbleVisible = visible
            instance?.bubble?.visibility = if (visible) View.VISIBLE else View.GONE
        }

        fun start(context: Context) {
            val i = Intent(context, FloatingButtonService::class.java)
            context.startForegroundService(i)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, FloatingButtonService::class.java).setAction(ACTION_STOP))
        }

        fun openPanel(context: Context) {
            val msg = when (ImeBridge.openPanel()) {
                ImeBridge.OpenResult.Requested -> null
                ImeBridge.OpenResult.KeyboardNotActive ->
                    "VC Kod Paneli klavyesi seçili değil. Uygulamadaki Kurulum adımlarını tamamla."
                ImeBridge.OpenResult.NoConnection ->
                    "Giriş bağlantısı yok. Oyun ekranına bir kez dokunup tekrar dene."
            }
            if (msg != null) Toast.makeText(context.applicationContext, msg, Toast.LENGTH_LONG).show()
        }
    }
}

/** Bildirimdeki "Paneli Aç" eylemi. Bildirim perdesi kapanıp oyun odağı geri alsın diye kısa bekler. */
class PanelActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_OPEN) return
        val pending = goAsync()
        val app = context.applicationContext
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                FloatingButtonService.openPanel(app)
            } finally {
                pending.finish()
            }
        }, 1200L)
    }

    companion object {
        const val ACTION_OPEN = "com.eavisionlabs.vckodpaneli.OPEN_PANEL"
    }
}
