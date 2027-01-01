package com.example.isikalarm

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
    private lateinit var cutLabel: TextView
    private lateinit var readiness: TextView
    private lateinit var thresholdSlider: Slider

    private var sensorManager: SensorManager? = null
    private var lightSensor: Sensor? = null
    private var currentLux = 0f

    private val handler = Handler(Looper.getMainLooper())
    private var testPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        thresholdLabel = findViewById(R.id.thresholdLabel)
        liveLux = findViewById(R.id.liveLux)
        holdLabel = findViewById(R.id.holdLabel)
        volLabel = findViewById(R.id.volLabel)
        cutLabel = findViewById(R.id.cutLabel)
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

        // Ses
        val volSlider = findViewById<Slider>(R.id.volSlider)
        volSlider.value = (Prefs.volume(this) / 5 * 5).coerceIn(10, 100).toFloat()
        volLabel.text = getString(R.string.volume_value, volSlider.value.toInt())
        volSlider.addOnChangeListener { _, value, fromUser ->
            volLabel.text = getString(R.string.volume_value, value.toInt())
            if (fromUser) Prefs.saveVolume(this, value.toInt())
        }

        val cutSlider = findViewById<Slider>(R.id.cutSlider)
        cutSlider.value = (Prefs.cut(this) / 5 * 5).coerceIn(0, 80).toFloat()
        cutLabel.text = getString(R.string.cut_value, cutSlider.value.toInt())
        cutSlider.addOnChangeListener { _, value, fromUser ->
            cutLabel.text = getString(R.string.cut_value, value.toInt())
            if (fromUser) Prefs.saveCut(this, value.toInt())
        }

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
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val vol = Prefs.volume(this) / 100f
        testPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(this@SettingsActivity, uri)
            setVolume(vol, vol)
            prepare()
            start()
        }
        handler.postDelayed({ stopTestSound() }, 2500L)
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
