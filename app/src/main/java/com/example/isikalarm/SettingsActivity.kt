package com.example.isikalarm

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider

/** Işık eşiği, süre, ses ve izin ayarları. */
class SettingsActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var thresholdLabel: TextView
    private lateinit var liveLux: TextView
    private lateinit var holdLabel: TextView
    private lateinit var volLabel: TextView
    private lateinit var lightVolLabel: TextView
    private lateinit var lightVolSlider: Slider
    private lateinit var volSlider: Slider
    private lateinit var toneCurrent: TextView
    private lateinit var fixPerms: MaterialButton
    private lateinit var readiness: TextView
    private lateinit var thresholdSlider: Slider

    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var currentLux = 0f

    private val handler = Handler(Looper.getMainLooper())
    private var testPlayer: MediaPlayer? = null

    private val systemPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode != RESULT_OK) return@registerForActivityResult
            val uri: Uri? = r.data?.let {
                if (Build.VERSION.SDK_INT >= 33) {
                    it.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    it.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
                }
            }
            // null = "varsayılan" seçildi
            Prefs.saveTone(this, uri?.toString())
            refreshTone()
        }

    private val filePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: Exception) {
                // kalıcı izin verilmediyse yine de dene
            }
            Prefs.saveTone(this, uri.toString())
            refreshTone()
        }

    private fun pickSystemTone() {
        val current = Prefs.tone(this)?.let { Uri.parse(it) }
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, getString(R.string.tone_pick_title))
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI, Sound.defaultUri())
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current ?: Sound.defaultUri())
        systemPicker.launch(intent)
    }

    private fun refreshTone() {
        toneCurrent.text = getString(R.string.tone_current, Sound.title(this))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        thresholdLabel = findViewById(R.id.thresholdLabel)
        liveLux = findViewById(R.id.liveLux)
        holdLabel = findViewById(R.id.holdLabel)
        volLabel = findViewById(R.id.volLabel)
        lightVolLabel = findViewById(R.id.lightVolLabel)
        toneCurrent = findViewById(R.id.toneCurrent)
        fixPerms = findViewById(R.id.btnFixPerms)
        readiness = findViewById(R.id.readiness)
        thresholdSlider = findViewById(R.id.thresholdSlider)

        findViewById<ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        // Işık eşiği
        thresholdSlider.value = Prefs.progressFromLux(Prefs.thresholdLux(this)).toFloat()
        setThresholdLabel(thresholdSlider.value.toInt())
        thresholdSlider.addOnChangeListener { _, value, fromUser ->
            setThresholdLabel(value.toInt())
            if (fromUser) Prefs.saveThreshold(this, Prefs.luxFromProgress(value.toInt()))
        }

        // Kesintisiz ışık süresi
        val holdSlider = findViewById<Slider>(R.id.holdSlider)
        holdSlider.value = (Prefs.holdSec(this) / 5 * 5).coerceIn(5, 120).toFloat()
        holdLabel.text = getString(R.string.hold_value, holdSlider.value.toInt())
        holdSlider.addOnChangeListener { _, value, fromUser ->
            holdLabel.text = getString(R.string.hold_value, value.toInt())
            if (fromUser) Prefs.saveHoldSec(this, value.toInt())
        }

        // Ses: normal (karanlıkta) düzey ve ışık varken düzey
        volSlider = findViewById(R.id.volSlider)
        lightVolSlider = findViewById(R.id.lightVolSlider)
        volSlider.value = (Prefs.volume(this) / 5 * 5).coerceIn(10, 100).toFloat()
        lightVolSlider.value = (Prefs.lightVolume(this) / 5 * 5).coerceIn(5, 100).toFloat()
        volLabel.text = getString(R.string.volume_value, volSlider.value.toInt())
        lightVolLabel.text = getString(R.string.light_vol_value, lightVolSlider.value.toInt())
        volSlider.addOnChangeListener { _, value, fromUser ->
            volLabel.text = getString(R.string.volume_value, value.toInt())
            if (fromUser) {
                Prefs.saveVolume(this, value.toInt())
                // Işık varken ses, alarm sesinden yüksek olamaz.
                if (lightVolSlider.value > value) lightVolSlider.value = value
            }
        }
        lightVolSlider.addOnChangeListener { _, value, fromUser ->
            lightVolLabel.text = getString(R.string.light_vol_value, value.toInt())
            if (fromUser) {
                val v = minOf(value, volSlider.value)
                if (v != value) lightVolSlider.value = v
                Prefs.saveLightVolume(this, v.toInt())
            }
        }

        // Melodi
        findViewById<MaterialButton>(R.id.btnToneSystem).setOnClickListener { pickSystemTone() }
        findViewById<MaterialButton>(R.id.btnToneFile).setOnClickListener {
            filePicker.launch(arrayOf("audio/*"))
        }
        refreshTone()

        findViewById<MaterialButton>(R.id.btnUseCurrent).setOnClickListener {
            val p = Prefs.progressFromLux(currentLux)
            thresholdSlider.value = p.toFloat()
            Prefs.saveThreshold(this, Prefs.luxFromProgress(p))
            setThresholdLabel(p)
        }
        findViewById<MaterialButton>(R.id.btnTestSound).setOnClickListener { playTestSound() }
        findViewById<MaterialButton>(R.id.btnFixPerms).setOnClickListener { Readiness.fixNext(this) }
        findViewById<MaterialButton>(R.id.btnAppSettings).setOnClickListener {
            Readiness.openAppSettings(this)
        }
        findViewById<MaterialButton>(R.id.btnTestNow).setOnClickListener {
            AlarmService.start(this, getString(R.string.test_label), Fmt.now())
        }

        sensorManager = getSystemService(SensorManager::class.java)
        lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (lightSensor == null) liveLux.setText(R.string.no_sensor)
    }

    override fun onResume() {
        super.onResume()
        lightSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        readiness.text = Readiness.checklist(this)
        // Tüm izinler verildiyse 'eksik izinleri tamamla' butonu görünmez.
        fixPerms.visibility = if (Readiness.permissionsOk(this)) View.GONE else View.VISIBLE
    }

    override fun onPause() {
        sensorManager?.unregisterListener(this)
        stopTestSound()
        super.onPause()
    }

    override fun onSensorChanged(event: SensorEvent) {
        currentLux = event.values[0]
        liveLux.text = getString(R.string.live_lux, currentLux.toInt())
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun setThresholdLabel(progress: Int) {
        thresholdLabel.text = getString(R.string.threshold_value, Prefs.luxFromProgress(progress).toInt())
    }

    private fun playTestSound() {
        stopTestSound()
        try {
            val (mp, fellBack) = Sound.create(this, Prefs.volume(this) / 100f)
            testPlayer = mp
            mp.start()
            if (fellBack) Toast.makeText(this, R.string.tone_error, Toast.LENGTH_SHORT).show()
            handler.postDelayed({ stopTestSound() }, 3000L)
        } catch (e: Exception) {
            Toast.makeText(this, R.string.tone_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopTestSound() {
        handler.removeCallbacksAndMessages(null)
        testPlayer?.run {
            runCatching { stop() }
            release()
        }
        testPlayer = null
    }
}
