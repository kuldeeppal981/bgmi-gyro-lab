package com.gyrokeeper

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener

/** Sensor listener; like the original, it reads values but does nothing with them. */
class Y5 : SensorEventListener {
    override fun onSensorChanged(event: SensorEvent?) {}
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
