package com.deve.os

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager

/** A small draggable orb drawn over other apps. Tap = open DEVE and listen. Hold = hide. */
class FloatOrbService : Service() {
    companion object {
        @Volatile var accentColor: Int = Color.parseColor("#22D3C5")
        @Volatile private var inst: FloatOrbService? = null
        fun setAccent(c: Int) { accentColor = c; inst?.orb?.postInvalidate() }
    }

    private var wm: WindowManager? = null
    var orb: OrbView? = null

    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, f: Int, id: Int): Int = START_NOT_STICKY

    override fun onCreate() {
        super.onCreate()
        inst = this
        startFg()
        if (!Settings.canDrawOverlays(this)) { stopSelf(); return }
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val d = resources.displayMetrics.density
        val size = (64 * d).toInt()
        val lp = WindowManager.LayoutParams(
            size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT)
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = (16 * d).toInt()
        lp.y = (220 * d).toInt()
        val v = OrbView(this)
        var sx = 0f; var sy = 0f; var ox = 0; var oy = 0; var moved = false; var t0 = 0L
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; ox = lp.x; oy = lp.y; moved = false; t0 = System.currentTimeMillis() }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - sx; val dy = e.rawY - sy
                    if (Math.abs(dx) > 12 * d || Math.abs(dy) > 12 * d) moved = true
                    if (moved) { lp.x = ox + dx.toInt(); lp.y = oy + dy.toInt(); wm?.updateViewLayout(v, lp) }
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        if (System.currentTimeMillis() - t0 > 650) stopSelf()
                        else startActivity(Intent(this, MainActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            .putExtra("listen", true))
                    }
                }
            }
            true
        }
        wm?.addView(v, lp)
        orb = v
    }

    private fun startFg() {
        val ch = "deve_orb"
        if (Build.VERSION.SDK_INT >= 26) {
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(ch, "DEVE floating orb", NotificationManager.IMPORTANCE_MIN))
        }
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, ch) else Notification.Builder(this)
        val n = b.setContentTitle("DEVE orb is floating").setContentText("Hold the orb to hide it")
            .setSmallIcon(android.R.drawable.presence_online).build()
        if (Build.VERSION.SDK_INT >= 34) startForeground(7, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        else startForeground(7, n)
    }

    override fun onDestroy() {
        inst = null
        orb?.let { try { wm?.removeView(it) } catch (e: Exception) { } }
        super.onDestroy()
    }

    class OrbView(c: android.content.Context) : View(c) {
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.2f * resources.displayMetrics.density }
        private val core = Paint(Paint.ANTI_ALIAS_FLAG)
        private var angle = 0f
        private val anim = ValueAnimator.ofFloat(0f, 360f).apply {
            duration = 9000; repeatCount = ValueAnimator.INFINITE; interpolator = android.view.animation.LinearInterpolator()
            addUpdateListener { angle = it.animatedValue as Float; invalidate() }
        }
        override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
        override fun onDetachedFromWindow() { anim.cancel(); super.onDetachedFromWindow() }
        override fun onDraw(cv: Canvas) {
            val cx = width / 2f; val cy = height / 2f; val r = width * 0.44f
            val a = accentColor
            core.shader = RadialGradient(cx, cy, r * 0.55f, intArrayOf(a, Color.argb(0, Color.red(a), Color.green(a), Color.blue(a))), null, Shader.TileMode.CLAMP)
            cv.drawCircle(cx, cy, r * 0.55f, core)
            ring.color = a
            for (i in 0..2) {
                cv.save()
                cv.rotate((if (i % 2 == 0) angle else -angle) + i * 60f, cx, cy)
                cv.drawOval(RectF(cx - r, cy - r * 0.36f, cx + r, cy + r * 0.36f), ring)
                cv.restore()
            }
        }
    }
}
