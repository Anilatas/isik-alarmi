package com.example.isikalarm

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import kotlin.random.Random

/** Alarm çalarken gösterilen ekran: ışık seviyesi, 30 sn ilerleme çubuğu ve acil kapatma. */
class AlarmActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var luxText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var seconds: TextView

    private var a = 0
    private var b = 0

    private val refresh = object : Runnable {
        override fun run() {
            if (!AlarmState.active) {
                finish()
                return
            }
            val lux = AlarmState.lux.toInt()
            val th = AlarmState.thresholdLux.toInt()
            luxText.text = getString(R.string.alarm_lux, lux, th)

            val holdSec = (Prefs.HOLD_MS / 1000).toInt()
            val doneSec = (AlarmState.progressMs / 1000).toInt()
            progress.progress = (AlarmState.progressMs * 1000 / Prefs.HOLD_MS).toInt()
            seconds.text = getString(R.string.alarm_seconds, doneSec, holdSec)

            status.text = when {
                !AlarmState.hasSensor -> getString(R.string.no_sensor)
                !AlarmState.gotReading -> getString(R.string.alarm_waiting_sensor)
                AlarmState.lux >= AlarmState.thresholdLux -> getString(R.string.alarm_status_ok)
                else -> getString(R.string.alarm_status_dark)
            }
            handler.postDelayed(this, 200)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContentView(R.layout.activity_alarm)

        status = findViewById(R.id.alarmStatus)
        luxText = findViewById(R.id.alarmLux)
        progress = findViewById(R.id.alarmProgress)
        seconds = findViewById(R.id.alarmSeconds)
        findViewById<TextView>(R.id.alarmHint).text =
            getString(R.string.alarm_hint, (Prefs.HOLD_MS / 1000).toInt())

        val box = findViewById<View>(R.id.emergencyBox)
        val question = findViewById<TextView>(R.id.emergencyQuestion)
        val answer = findViewById<EditText>(R.id.emergencyAnswer)

        findViewById<Button>(R.id.emergencyBtn).setOnClickListener {
            a = Random.nextInt(21, 90)
            b = Random.nextInt(21, 90)
            question.text = getString(R.string.emergency_question, a, b)
            answer.text.clear()
            box.visibility = View.VISIBLE
        }
        findViewById<Button>(R.id.emergencySubmit).setOnClickListener {
            if (answer.text.toString().trim() == (a * b).toString()) {
                AlarmService.stop(this)
            } else {
                Toast.makeText(this, R.string.emergency_wrong, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }

    // Geri tuşu alarmı kapatmasın.
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() = Unit
}
