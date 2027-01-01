package com.example.isikalarm

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicator
import kotlin.random.Random

/** Alarm çalarken gösterilen ekran: ışık seviyesi, ilerleme halkası ve acil kapatma. */
class AlarmActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var luxText: TextView
    private lateinit var progress: CircularProgressIndicator
    private lateinit var seconds: TextView
    private lateinit var ofText: TextView

    private var a = 0
    private var b = 0

    private val refresh = object : Runnable {
        override fun run() {
            if (!AlarmState.active) {
                finish()
                return
            }
            val hold = AlarmState.holdMs.coerceAtLeast(1000L)
            val done = AlarmState.progressMs.coerceIn(0L, hold)
            progress.setProgressCompat((done * 1000L / hold).toInt(), true)
            seconds.text = (done / 1000L).toString()
            ofText.text = getString(R.string.of_seconds, (hold / 1000L).toInt())
            luxText.text = getString(
                R.string.alarm_lux,
                AlarmState.lux.toInt(),
                AlarmState.thresholdLux.toInt()
            )

            val lightOk = AlarmState.hasSensor && AlarmState.gotReading
            val above = lightOk && AlarmState.lux >= AlarmState.thresholdLux
            when {
                !AlarmState.hasSensor -> {
                    status.setText(R.string.no_sensor)
                    status.setTextColor(getColor(R.color.ring_warn))
                }
                !AlarmState.gotReading -> {
                    status.setText(R.string.alarm_waiting_sensor)
                    status.setTextColor(getColor(R.color.ring_warn))
                }
                above -> {
                    status.setText(R.string.alarm_status_ok)
                    status.setTextColor(getColor(R.color.ring_ok))
                }
                else -> {
                    status.setText(R.string.alarm_status_dark)
                    status.setTextColor(getColor(R.color.ring_warn))
                }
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

        status = findViewById(R.id.ringStatus)
        luxText = findViewById(R.id.ringLux)
        progress = findViewById(R.id.ringProgress)
        seconds = findViewById(R.id.ringSeconds)
        ofText = findViewById(R.id.ringOf)
        progress.max = 1000

        val label = findViewById<TextView>(R.id.ringLabel)
        label.text = if (AlarmState.label.isBlank()) getString(R.string.wake_up) else AlarmState.label

        val box = findViewById<View>(R.id.emergencyBox)
        val question = findViewById<TextView>(R.id.emergencyQuestion)
        val answer = findViewById<EditText>(R.id.emergencyAnswer)

        findViewById<MaterialButton>(R.id.btnEmergency).setOnClickListener {
            a = Random.nextInt(21, 90)
            b = Random.nextInt(21, 90)
            question.text = getString(R.string.emergency_question, a, b)
            answer.text.clear()
            box.visibility = View.VISIBLE
        }
        findViewById<MaterialButton>(R.id.emergencySubmit).setOnClickListener {
            if (answer.text.toString().trim() == (a * b).toString()) {
                AlarmService.stop(this)
            } else {
                Toast.makeText(this, R.string.emergency_wrong, Toast.LENGTH_SHORT).show()
            }
        }

        // Geri tuşu alarmı kapatmasın.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = Unit
        })
    }

    override fun onResume() {
        super.onResume()
        handler.post(refresh)
    }

    override fun onPause() {
        handler.removeCallbacks(refresh)
        super.onPause()
    }
}
