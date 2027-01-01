package com.example.isikalarm

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Ana ekran: alarm saati, ışık eşiği, canlı lux değeri, izin durumu. */
class MainActivity : Activity(), SensorEventListener {

    private lateinit var timePicker: TimePicker
    private lateinit var seek: SeekBar
    private lateinit var thresholdLabel: TextView
    private lateinit var liveLux: TextView
    private lateinit var status: TextView
    private lateinit var readiness: TextView

    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var currentLux = 0f

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        timePicker = findViewById(R.id.timePicker)
        seek = findViewById(R.id.thresholdSeek)
        thresholdLabel = findViewById(R.id.thresholdLabel)
        liveLux = findViewById(R.id.liveLux)
        status = findViewById(R.id.status)
        readiness = findViewById(R.id.readiness)

        findViewById<TextView>(R.id.hint).text =
            getString(R.string.hint_main, (Prefs.HOLD_MS / 1000).toInt())

        timePicker.setIs24HourView(true)
        timePicker.hour = Prefs.hour(this)
        timePicker.minute = Prefs.minute(this)

        seek.progress = Prefs.progressFromLux(Prefs.thresholdLux(this))
        updateThresholdLabel()
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, fromUser: Boolean) {
                updateThresholdLabel()
                if (fromUser) Prefs.saveThreshold(this@MainActivity, Prefs.luxFromProgress(p))
            }
            override fun onStartTrackingTouch(s: SeekBar?) = Unit
            override fun onStopTrackingTouch(s: SeekBar?) = Unit
        })

        sensorManager = getSystemService(SensorManager::class.java)
        lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (lightSensor == null) liveLux.setText(R.string.no_sensor)

        findViewById<Button>(R.id.useCurrent).setOnClickListener {
            seek.progress = Prefs.progressFromLux(currentLux)
            Prefs.saveThreshold(this, Prefs.luxFromProgress(seek.progress))
        }
        findViewById<Button>(R.id.fixPerms).setOnClickListener { fixNextPermission() }
        findViewById<Button>(R.id.appSettings).setOnClickListener { openAppSettings() }
        findViewById<Button>(R.id.setAlarm).setOnClickListener { scheduleAlarm() }
        findViewById<Button>(R.id.cancelAlarm).setOnClickListener { cancelAlarm() }
        findViewById<Button>(R.id.testAlarm).setOnClickListener {
            Prefs.saveThreshold(this, Prefs.luxFromProgress(seek.progress))
            startForegroundService(Intent(this, AlarmService::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        lightSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        updateReadiness()
        showSavedAlarm()
    }

    override fun onPause() {
        sensorManager?.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        currentLux = event.values[0]
        liveLux.text = getString(R.string.live_lux, currentLux.toInt())
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        updateReadiness()
    }

    private fun updateThresholdLabel() {
        thresholdLabel.text = getString(
            R.string.threshold_value,
            Prefs.luxFromProgress(seek.progress).toInt()
        )
    }

    // ---------- Arka planda güvenilir çalışma için gereken izinler ----------

    private fun sensorOk() = lightSensor != null

    private fun notifOk() = Build.VERSION.SDK_INT < 33 ||
        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun fsiOk() = Build.VERSION.SDK_INT < 34 ||
        getSystemService(NotificationManager::class.java).canUseFullScreenIntent()

    private fun batteryOk() =
        getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    private fun allReady() = sensorOk() && notifOk() && fsiOk() && batteryOk()

    private fun updateReadiness() {
        val sb = StringBuilder()
        fun line(ok: Boolean, label: Int) {
            sb.append(if (ok) "✓  " else "✗  ").append(getString(label)).append('\n')
        }
        line(sensorOk(), R.string.chk_sensor)
        line(notifOk(), R.string.chk_notif)
        line(fsiOk(), R.string.chk_fsi)
        line(batteryOk(), R.string.chk_battery)
        readiness.text = sb.toString().trimEnd()
    }

    /** Eksik olan ilk izni ister; hepsi tamamsa bilgi verir. Her adımdan dönünce tekrar basılır. */
    private fun fixNextPermission() {
        when {
            !notifOk() ->
                requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
            !fsiOk() -> openSettings(
                Intent(
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:$packageName")
                )
            )
            !batteryOk() -> {
                // Özel izin gerektirmeyen ayar ekranı: listeden uygulamayı bulup "Optimize etme" seç.
                Toast.makeText(this, R.string.battery_hint, Toast.LENGTH_LONG).show()
                openSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
            else -> Toast.makeText(this, R.string.ready_ok, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openSettings(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            openAppSettings()
        }
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }

    // ---------- Alarm kurma ----------

    private fun scheduleAlarm() {
        val h = timePicker.hour
        val m = timePicker.minute
        Prefs.saveTime(this, h, m)
        Prefs.saveThreshold(this, Prefs.luxFromProgress(seek.progress))

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        AlarmScheduler.schedule(this, cal.timeInMillis)
        showSavedAlarm()

        val msg = if (allReady()) status.text else getString(R.string.ready_missing_warning)
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun cancelAlarm() {
        AlarmScheduler.cancel(this)
        status.setText(R.string.alarm_cancelled)
    }

    private fun showSavedAlarm() {
        if (Prefs.alarmEnabled(this) && Prefs.alarmAt(this) > System.currentTimeMillis()) {
            val text = SimpleDateFormat("d MMM HH:mm", Locale("tr")).format(Date(Prefs.alarmAt(this)))
            status.text = getString(R.string.alarm_set_for, text)
        }
    }
}
