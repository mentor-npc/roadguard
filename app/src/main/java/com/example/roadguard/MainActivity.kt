// app/src/main/java/com/roadguard/MainActivity.kt
package com.roadguard

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.karumi.dexter.Dexter
import com.karumi.dexter.MultiplePermissionsReport
import com.karumi.dexter.PermissionToken
import com.karumi.dexter.listener.PermissionRequest
import com.karumi.dexter.listener.multi.MultiplePermissionsListener
import com.roadguard.data.database.PotholeDatabase
import com.roadguard.services.PotholeDetectionService
import com.roadguard.ui.MapsActivity
import kotlinx.coroutines.*
import kotlin.coroutines.CoroutineContext

class MainActivity : AppCompatActivity(), CoroutineScope {

    private lateinit var btnStartService: Button
    private lateinit var btnStopService: Button
    private lateinit var btnViewMap: Button
    private lateinit var tvStatus: TextView
    private lateinit var tvStats: TextView

    private var isServiceRunning = false
    private val job = SupervisorJob()
    override val coroutineContext: CoroutineContext = Dispatchers.Main + job

    companion object {
        private const val REQUEST_CODE = 100
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        setupClickListeners()
        checkPermissions()
        updateStats()
    }

    private fun initViews() {
        btnStartService = findViewById(R.id.btnStartService)
        btnStopService = findViewById(R.id.btnStopService)
        btnViewMap = findViewById(R.id.btnViewMap)
        tvStatus = findViewById(R.id.tvStatus)
        tvStats = findViewById(R.id.tvStats)
    }

    private fun setupClickListeners() {
        btnStartService.setOnClickListener {
            if (checkAllPermissions()) {
                startDetectionService()
            } else {
                checkPermissions()
            }
        }

        btnStopService.setOnClickListener {
            stopDetectionService()
        }

        btnViewMap.setOnClickListener {
            val intent = Intent(this, MapsActivity::class.java)
            startActivity(intent)
        }
    }

    private fun checkPermissions() {
        Dexter.withContext(this)
            .withPermissions(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                Manifest.permission.VIBRATE,
                Manifest.permission.POST_NOTIFICATIONS
            )
            .withListener(object : MultiplePermissionsListener {
                override fun onPermissionsChecked(report: MultiplePermissionsReport) {
                    if (report.areAllPermissionsGranted()) {
                        Toast.makeText(this@MainActivity, "All permissions granted!", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@MainActivity, "Some permissions are denied", Toast.LENGTH_LONG).show()
                    }
                }

                override fun onPermissionRationaleShouldBeShown(
                    permissions: List<PermissionRequest>,
                    token: PermissionToken
                ) {
                    token.continuePermissionRequest()
                }
            })
            .check()
    }

    private fun checkAllPermissions(): Boolean {
        val permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            Manifest.permission.VIBRATE
        )

        return permissions.all {
            ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun startDetectionService() {
        val intent = Intent(this, PotholeDetectionService::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        isServiceRunning = true
        updateUI()
        Toast.makeText(this, "RoadGuard service started", Toast.LENGTH_SHORT).show()
    }

    private fun stopDetectionService() {
        val intent = Intent(this, PotholeDetectionService::class.java)
        stopService(intent)

        isServiceRunning = false
        updateUI()
        Toast.makeText(this, "RoadGuard service stopped", Toast.LENGTH_SHORT).show()
    }

    private fun updateUI() {
        tvStatus.text = if (isServiceRunning) "Status: Active 🟢" else "Status: Inactive 🔴"
        btnStartService.isEnabled = !isServiceRunning
        btnStopService.isEnabled = isServiceRunning
    }

    private fun updateStats() {
        launch {
            while (true) {
                val database = PotholeDatabase.getDatabase(this@MainActivity)
                val count = database.potholeDao().getUnsyncedCount()
                tvStats.text = "Unsynced reports: $count"
                delay(5000)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}