package com.gyrokeeper

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Random

class FA : Activity(), SensorEventListener {

    private val bg = Color.parseColor("#0F1115")
    private val offColor = Color.parseColor("#2A2F3A")
    private val onColor = Color.parseColor("#FF6B2C")

    private lateinit var button: TextView
    private lateinit var status: TextView
    private lateinit var timer: TextView
    private lateinit var readout: TextView
    private lateinit var gyroCheck: TextView

    private val random = Random()
    private val onFire = arrayOf("On fire!!!", "Defeat your opponents!", "Make me proud!!!")
    private val handler = Handler(Looper.getMainLooper())
    private var sm: SensorManager? = null
    private var gyro: Sensor? = null
    private var message = ""

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, 500)
        }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun label(size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        textSize = size
        setTextColor(color)
        gravity = Gravity.CENTER
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val version = packageManager.getPackageInfo(packageName, 0).versionName
        val title = label(22f, Color.WHITE, true).apply { text = "Gyro Keeper" }
        val ver = label(12f, Color.GRAY).apply { text = "v$version" }

        button = label(28f, Color.WHITE, true).apply {
            val size = dp(200)
            layoutParams = LinearLayout.LayoutParams(size, size).apply { topMargin = dp(40); bottomMargin = dp(32) }
            setOnClickListener { toggle() }
        }
        status = label(20f, Color.WHITE, true)
        timer = label(16f, Color.LTGRAY).apply { setPadding(0, dp(6), 0, dp(20)) }
        gyroCheck = label(14f, Color.LTGRAY)
        readout = label(14f, Color.LTGRAY).apply { typeface = Typeface.MONOSPACE; setPadding(0, dp(6), 0, dp(20)) }
        val info = label(13f, Color.parseColor("#E0A030"))

        val battery = Button(this).apply {
            text = "Battery tips: set to Unrestricted"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }
        val tips = label(12f, Color.GRAY).apply {
            text = "Also lock this app in Recents so your phone doesn't close it."
            setPadding(0, dp(8), 0, 0)
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(bg)
            setPadding(dp(24), dp(48), dp(24), dp(24))
            addView(title); addView(ver); addView(button)
            addView(status); addView(timer); addView(gyroCheck); addView(readout)
            addView(info); addView(battery, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            addView(tips)
        })

        sm = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        gyro = sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
        gyroCheck.text = if (gyro != null) "✔ Gyroscope found" else "✘ Gyro not present…sorry"

        val mem = ActivityManager.MemoryInfo()
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mem)
        if (mem.totalMem / 1_000_000 < 2100) {
            info.text = "This device has low RAM.\nHeavy games may force Gyro Keeper to stop."
        }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        // Display-only listener for the live readout. The keep-alive work is done by HS.
        gyro?.let { sm?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
        handler.post(tick)
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacks(tick)
        sm?.unregisterListener(this)
    }

    private fun toggle() {
        button.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        val i = Intent(this, HS::class.java)
        i.putExtra(if (HS.running) HS.EXTRA_STOP else HS.EXTRA_START, true)
        startForegroundService(i)
        if (!HS.running) message = onFire[random.nextInt(onFire.size)]
        handler.postDelayed({ refresh() }, 300)
    }

    private fun refresh() {
        val on = HS.running
        button.text = if (on) "STOP" else "START"
        button.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (on) onColor else offColor)
        }
        if (on && message.isEmpty()) message = onFire[random.nextInt(onFire.size)]
        status.text = if (on) message else "Tap to start"
        if (on) {
            val s = (SystemClock.elapsedRealtime() - HS.startedAt) / 1000
            timer.text = "Active for %02d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60)
        } else {
            message = ""
            timer.text = "Not running"
        }
    }

    override fun onSensorChanged(e: SensorEvent?) {
        val v = e?.values ?: return
        readout.text = "x %.2f   y %.2f   z %.2f  rad/s".format(v[0], v[1], v[2])
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
