package com.example.isikalarm

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.timepicker.MaterialTimePicker
import com.google.android.material.timepicker.TimeFormat

/** Alarm ekleme ve düzenleme ekranı. */
class EditAlarmActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "id"
    }

    private var alarmId = -1
    private var hour = 7
    private var minute = 0
    private var days = 31   // varsayılan: hafta içi

    private lateinit var timeView: TextView
    private lateinit var nextView: TextView
    private lateinit var labelInput: TextInputEditText

    private val dayViews = ArrayList<TextView>()
    private val presetViews = ArrayList<TextView>()
    private val presets = listOf(
        Pair(R.string.preset_all, 127),
        Pair(R.string.preset_week, 31),
        Pair(R.string.preset_end, 96),
        Pair(R.string.preset_once, 0)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit)

        alarmId = intent.getIntExtra(EXTRA_ID, -1)
        val existing = AlarmStore.get(this, alarmId)

        timeView = findViewById(R.id.editTime)
        nextView = findViewById(R.id.editNext)
        labelInput = findViewById(R.id.editLabel)

        findViewById<TextView>(R.id.editTitle).setText(
            if (existing == null) R.string.edit_new else R.string.edit_existing
        )

        if (existing != null) {
            hour = existing.hour
            minute = existing.minute
            days = existing.days
            labelInput.setText(existing.label)
            findViewById<MaterialButton>(R.id.btnDelete).visibility = View.VISIBLE
        }

        buildDays()
        buildPresets()
        refresh()

        timeView.setOnClickListener { pickTime() }
        findViewById<ImageButton>(R.id.btnClose).setOnClickListener { finish() }
        findViewById<MaterialButton>(R.id.btnSave).setOnClickListener { save() }
        findViewById<MaterialButton>(R.id.btnDelete).setOnClickListener { delete() }

        // Yeni alarmda saat seçici kendiliğinden açılır.
        if (existing == null) timeView.post { pickTime() }
    }

    private fun buildDays() {
        val row = findViewById<LinearLayout>(R.id.editDays)
        val margin = DayChips.dp(this, 3)
        for (i in 0..6) {
            val tv = DayChips.pill(this, Fmt.DAY_SHORT[i], false, 13f)
            val lp = LinearLayout.LayoutParams(0, DayChips.dp(this, 46), 1f)
            lp.marginStart = margin
            lp.marginEnd = margin
            tv.setOnClickListener {
                days = days xor (1 shl i)
                refresh()
            }
            row.addView(tv, lp)
            dayViews.add(tv)
        }
    }

    private fun buildPresets() {
        val row = findViewById<LinearLayout>(R.id.editPresets)
        val margin = DayChips.dp(this, 3)
        for (p in presets) {
            val tv = DayChips.pill(this, getString(p.first), false, 12f)
            val lp = LinearLayout.LayoutParams(0, DayChips.dp(this, 38), 1f)
            lp.marginStart = margin
            lp.marginEnd = margin
            tv.setOnClickListener {
                days = p.second
                refresh()
            }
            row.addView(tv, lp)
            presetViews.add(tv)
        }
    }

    private fun refresh() {
        timeView.text = Fmt.time(hour, minute)
        for (i in 0..6) DayChips.stylePill(dayViews[i], (days and (1 shl i)) != 0)
        for (i in presets.indices) DayChips.stylePill(presetViews[i], presets[i].second == days)

        val preview = Alarm(0, hour, minute, days, "", true).armed()
        val t = AlarmScheduler.triggerTime(preview)
        nextView.text = getString(R.string.will_ring, Fmt.duration(t - System.currentTimeMillis()))
    }

    private fun pickTime() {
        val picker = MaterialTimePicker.Builder()
            .setTimeFormat(TimeFormat.CLOCK_24H)
            .setHour(hour)
            .setMinute(minute)
            .setInputMode(MaterialTimePicker.INPUT_MODE_CLOCK)
            .setTitleText(R.string.time_picker_title)
            .build()
        picker.addOnPositiveButtonClickListener {
            hour = picker.hour
            minute = picker.minute
            refresh()
        }
        picker.show(supportFragmentManager, "time")
    }

    private fun save() {
        val label = labelInput.text?.toString()?.trim().orEmpty()
        val id = if (alarmId >= 0) alarmId else AlarmStore.newId(this)
        val alarm = Alarm(id, hour, minute, days, label, true).armed()
        AlarmStore.upsert(this, alarm)
        AlarmScheduler.schedule(this, alarm)
        val t = AlarmScheduler.triggerTime(alarm)
        Toast.makeText(
            this,
            getString(R.string.rings_in, Fmt.duration(t - System.currentTimeMillis())),
            Toast.LENGTH_SHORT
        ).show()
        finish()
    }

    private fun delete() {
        if (alarmId >= 0) {
            AlarmScheduler.cancel(this, alarmId)
            AlarmStore.delete(this, alarmId)
        }
        finish()
    }
}
