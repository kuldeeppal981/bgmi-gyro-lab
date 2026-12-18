package com.gyrokeeper

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

class MainActivity : Activity() {

    private lateinit var label: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        label = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.CENTER
            setOnClickListener {
                val i = Intent(this@MainActivity, GyroService::class.java)
                i.putExtra(if (GyroService.running) GyroService.EXTRA_STOP else GyroService.EXTRA_START, true)
                startForegroundService(i)
                postDelayed({ refresh() }, 300)
            }
        }
        setContentView(label)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun refresh() {
        label.text = if (GyroService.running) "On fire!!!\n(tap to stop)" else "Tap to start"
    }
}
