// app/src/main/java/com/roadguard/services/PotholeDetectionService.kt
package com.roadguard.services

import android.app.*
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.roadguard.MainActivity
import com.roadguard.R
import com.roadguard.data.database.PotholeDatabase
import com.roadguard.data.database.PotholeEntity
import com.roadguard.data.models.Pothole
import com.roadguard.data.repository.PotholeRepository
import kotlinx.coroutines.*
import kotlin.math.sqrt

class PotholeDetectionService : Service(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var repository: PotholeRepository

    private var accelerometer: Sensor? = null
    private var vibrationDetected = false
    private var lastVibrationTime = 0L
    private var lastLocationUpdate = System.currentTimeMillis()

    // Signal processing variables
    private val accelerationHistory = mutableListOf<Float>()
    private val smoothingWindow = 10
    private val threshold = 25.0f // m/s^2 threshold for pothole detection
    private val debounceTime = 2000L // milliseconds

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    companion object {
        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "pothole_detection_channel"
    }

    override fun onCreate() {
        super.onCreate()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        val database = PotholeDatabase.getDatabase(this)
        repository = PotholeRepository(database, RetrofitClient.apiService)

        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        startDetection()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pothole Detection Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Detects and reports potholes while driving"
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("RoadGuard Active")
            .setContentText("Monitoring road conditions...")
            .setSmallIcon(R.drawable.ic_notification)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun startDetection() {
        accelerometer?.let {
            sensorManager.registerListener(
                this,
                it,
                SensorManager.SENSOR_DELAY_FASTEST
            )
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                val x = it.values[0]
                val y = it.values[1]
                val z = it.values[2]

                // Calculate magnitude of acceleration
                val magnitude = sqrt((x * x + y * y + z * z).toDouble()).toFloat()

                // Apply smoothing
                accelerationHistory.add(magnitude)
                if (accelerationHistory.size > smoothingWindow) {
                    accelerationHistory.removeAt(0)
                }

                val smoothedMagnitude = accelerationHistory.average().toFloat()

                // Check for pothole
                val currentTime = System.currentTimeMillis()
                if (smoothedMagnitude > threshold &&
                    !vibrationDetected &&
                    currentTime - lastVibrationTime > debounceTime) {

                    vibrationDetected = true
                    lastVibrationTime = currentTime

                    // Trigger vibration feedback
                    vibratePhone()

                    // Record pothole
                    recordPothole(smoothedMagnitude)

                    // Reset after delay
                    serviceScope.launch {
                        delay(1000)
                        vibrationDetected = false
                    }
                }
            }
        }
    }

    private fun vibratePhone() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(300, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(300)
        }
    }

    private fun recordPothole(acceleration: Float) {
        serviceScope.launch {
            try {
                // Get current location
                val location = fusedLocationClient.lastLocation.await()

                if (location != null) {
                    val potholeEntity = PotholeEntity(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        severity = calculateSeverity(acceleration),
                        timestamp = System.currentTimeMillis(),
                        speed = location.speed,
                        acceleration = acceleration
                    )

                    // Save to local database
                    repository.savePotholeLocally(potholeEntity)

                    // Try to sync immediately
                    repository.syncUnsyncedPotholes()

                    // Show notification
                    showPotholeDetectedNotification()
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun calculateSeverity(acceleration: Float): Int {
        return when {
            acceleration > 40 -> 5 // Severe
            acceleration > 35 -> 4
            acceleration > 30 -> 3
            acceleration > 25 -> 2
            else -> 1
        }
    }

    private fun showPotholeDetectedNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Pothole Detected!")
            .setContentText("Location saved and reported")
            .setSmallIcon(R.drawable.ic_warning)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        sensorManager.unregisterListener(this)
        serviceScope.cancel()
    }
}