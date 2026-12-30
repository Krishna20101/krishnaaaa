package com.krishna.assistant.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.krishna.assistant.MainActivity

/**
 * Chhota floating bubble — har waqt dikhta hai, rang se pata chalta hai
 * app kya kar raha hai: idle / listening / thinking / speaking.
 */
class KrishnaBubbleService : Service() {

    private var windowManager: WindowManager? = null
    private var bubble: TextView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    override fun onCreate() {
        super.onCreate()
        if (!canDraw(this)) { stopSelf(); return }
        addBubble()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STATE -> paint(intent.getIntExtra(EXTRA_STATE, STATE_IDLE))
            ACTION_HIDE -> { removeBubble(); stopSelf() }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeBubble()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---------- UI ----------

    private fun addBubble() {
        if (bubble != null) return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val view = TextView(this).apply {
            text = "K"
            setTextColor(Color.parseColor("#04121A"))
            textSize = 20f
            gravity = Gravity.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            background = circle(STATE_IDLE)
            elevation = 12f
        }

        val params = WindowManager.LayoutParams(
            SIZE,
            SIZE,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 420
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()
                    runCatching { wm.updateViewLayout(view, params) }
                    true
                }
                else -> false
            }
        }

        view.setOnClickListener { openApp() }

        runCatching {
            wm.addView(view, params)
            bubble = view
            layoutParams = params
        }
    }

    private fun removeBubble() {
        val view = bubble ?: return
        runCatching { windowManager?.removeView(view) }
        bubble = null
    }

    private fun paint(state: Int) {
        bubble?.background = circle(state)
        val label = when (state) {
            STATE_LISTENING -> "\uD83C\uDFA4"
            STATE_THINKING -> "…"
            STATE_SPEAKING -> "\uD83D\uDD0A"
            else -> "K"
        }
        bubble?.text = label
    }

    private fun circle(state: Int): GradientDrawable {
        val color = when (state) {
            STATE_LISTENING -> Color.parseColor("#22C55E")
            STATE_THINKING -> Color.parseColor("#7C4DFF")
            STATE_SPEAKING -> Color.parseColor("#F59E0B")
            else -> Color.parseColor("#00E5FF")
        }
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(3, Color.parseColor("#05070A"))
        }
    }

    private fun openApp() {
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra("start_listening", true)
            )
        }
    }

    companion object {
        const val STATE_IDLE = 0
        const val STATE_LISTENING = 1
        const val STATE_THINKING = 2
        const val STATE_SPEAKING = 3

        private const val ACTION_STATE = "com.krishna.assistant.bubble.STATE"
        private const val ACTION_HIDE = "com.krishna.assistant.bubble.HIDE"
        private const val EXTRA_STATE = "state"
        private const val SIZE = 132

        fun canDraw(context: Context): Boolean =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                Settings.canDrawOverlays(context)
            else true

        fun show(context: Context) {
            runCatching { context.startService(Intent(context, KrishnaBubbleService::class.java)) }
        }

        fun hide(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, KrishnaBubbleService::class.java).setAction(ACTION_HIDE)
                )
            }
        }

        fun setState(context: Context, state: Int) {
            runCatching {
                context.startService(
                    Intent(context, KrishnaBubbleService::class.java)
                        .setAction(ACTION_STATE)
                        .putExtra(EXTRA_STATE, state)
                )
            }
        }
    }
}
