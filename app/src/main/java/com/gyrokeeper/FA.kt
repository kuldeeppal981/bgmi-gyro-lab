package com.gyrokeeper

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import java.util.Random

class FA : Activity() {

    private lateinit var title: TextView
    private lateinit var msg: TextView
    private lateinit var info: TextView
    private val random = Random()
    private val onFire = arrayOf("On fire!!!", "Defeat your opponents!", "Make me proud!!!")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = TextView(this).apply {
            textSize = 20f; gravity = Gravity.CENTER
            val v = packageManager.getPackageInfo(packageName, 0).versionName
            text = "Gyro Keeper v$v"
        }
        msg = TextView(this).apply {
            textSize = 26f; gravity = Gravity.CENTER; setPadding(0, 96, 0, 96)
            setOnClickListener { toggle() }
        }
        info = TextView(this).apply { gravity = Gravity.CENTER }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(title); addView(msg); addView(info)
        })

        val mem = ActivityManager.MemoryInfo()
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(mem)
        if (mem.totalMem / 1_000_000 < 2100) {
            info.text = "This device has low RAM.\nHeavy games may force Gyro Keeper to stop."
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun toggle() {
        val i = Intent(this, HS::class.java)
        i.putExtra(if (HS.running) HS.EXTRA_STOP else HS.EXTRA_START, true)
        startForegroundService(i)
        msg.postDelayed({ refresh() }, 300)
    }

    private fun refresh() {
        msg.text = if (HS.running) onFire[random.nextInt(onFire.size)] else "Tap to start"
    }
}
