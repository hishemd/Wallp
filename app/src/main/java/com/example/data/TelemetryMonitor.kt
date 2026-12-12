package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import kotlin.math.atan2
import kotlin.math.sqrt

class TelemetryMonitor(
  context: Context,
  private val onBatteryUpdate: (percent: Int, isCharging: Boolean) -> Unit,
  private val onOrientationUpdate: (pitchDeg: Float, rollDeg: Float, azimuthDeg: Float) -> Unit,
) : SensorEventListener {

  private val appContext = context.applicationContext
  private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
  private val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
  private val magnetSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

  private val gravity = FloatArray(3)
  private val geomagnetic = FloatArray(3)
  private var hasGravity = false
  private var hasMagnet = false

  private var smoothPitch = 0f
  private var smoothRoll = 0f
  private var smoothAzimuth = 0f

  private var receiverRegistered = false
  private var sensorsRegistered = false

  private val batteryReceiver =
    object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        intent?.let { parseBatteryIntent(it) }
      }
    }

  fun startBatteryAndStatus() {
    if (receiverRegistered) return
    val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
    val sticky = appContext.registerReceiver(batteryReceiver, filter)
    sticky?.let { parseBatteryIntent(it) }
    receiverRegistered = true
  }

  fun stopBatteryAndStatus() {
    if (!receiverRegistered) return
    runCatching { appContext.unregisterReceiver(batteryReceiver) }
    receiverRegistered = false
  }

  fun startSensors() {
    if (sensorsRegistered || sensorManager == null) return
    accelSensor?.let {
      sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
    }
    magnetSensor?.let {
      sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
    }
    sensorsRegistered = true
  }

  fun stopSensors() {
    if (!sensorsRegistered || sensorManager == null) return
    sensorManager.unregisterListener(this)
    sensorsRegistered = false
  }

  private fun parseBatteryIntent(intent: Intent) {
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 85
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    onBatteryUpdate(pct, charging)
  }

  fun isOnline(): Boolean {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
  }

  override fun onSensorChanged(event: SensorEvent) {
    val alpha = 0.14f
    when (event.sensor.type) {
      Sensor.TYPE_ACCELEROMETER -> {
        for (i in 0..2) {
          gravity[i] = gravity[i] + alpha * (event.values[i] - gravity[i])
        }
        hasGravity = true
        // Compute direct pitch/roll fallback even if magnetometer is absent on emulator
        val ax = gravity[0]
        val ay = gravity[1]
        val az = gravity[2]
        val rollRad = atan2(-ax.toDouble(), sqrt((ay * ay + az * az).toDouble()))
        val pitchRad = atan2(ay.toDouble(), sqrt((ax * ax + az * az).toDouble()))
        // Neutral portrait hold is around ~45..70 deg; normalize around comfortable holding tilt
        val rawRoll = Math.toDegrees(rollRad).toFloat().coerceIn(-45f, 45f)
        val rawPitch = (Math.toDegrees(pitchRad).toFloat() - 55f).coerceIn(-30f, 30f)
        smoothRoll += 0.25f * (rawRoll - smoothRoll)
        smoothPitch += 0.25f * (rawPitch - smoothPitch)
      }
      Sensor.TYPE_MAGNETIC_FIELD -> {
        for (i in 0..2) {
          geomagnetic[i] = geomagnetic[i] + alpha * (event.values[i] - geomagnetic[i])
        }
        hasMagnet = true
      }
    }

    if (hasGravity && hasMagnet) {
      val rotMatrix = FloatArray(9)
      val incMatrix = FloatArray(9)
      if (SensorManager.getRotationMatrix(rotMatrix, incMatrix, gravity, geomagnetic)) {
        val orientation = FloatArray(3)
        SensorManager.getOrientation(rotMatrix, orientation)
        val rawAzimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
        // Smooth circular wrap
        var delta = rawAzimuth - smoothAzimuth
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        smoothAzimuth = (smoothAzimuth + 0.2f * delta + 360f) % 360f
      }
    }
    if (hasGravity) {
      onOrientationUpdate(smoothPitch, smoothRoll, smoothAzimuth)
    }
  }

  override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
