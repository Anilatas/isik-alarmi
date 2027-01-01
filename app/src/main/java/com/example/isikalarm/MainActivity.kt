package com.example.isikalarm

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton

/** Ana ekran: alarm listesi. */
class MainActivity : AppCompatActivity() {

    private lateinit var alarmAdapter: AlarmAdapter
    private lateinit var nextInfo: TextView
    private lateinit var empty: View
    private lateinit var banner: View

    private val handler = Handler(Looper.getMainLooper())
    private val ticker = object : Runnable {
        override fun run() {
            updateNext()
            handler.postDelayed(this, 30_000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        nextInfo = findViewById(R.id.nextInfo)
        empty = findViewById(R.id.empty)
        banner = findViewById(R.id.banner)

        alarmAdapter = AlarmAdapter(
            onClick = { openEdit(it.id) },
            onToggle = { alarm, on -> toggle(alarm, on) }
        )
        val list = findViewById<RecyclerView>(R.id.list)
        list.layoutManager = LinearLayoutManager(this)
        list.adapter = alarmAdapter

        findViewById<FloatingActionButton>(R.id.fab).setOnClickListener { openEdit(-1) }
        findViewById<ImageButton>(R.id.btnSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<MaterialButton>(R.id.btnFix).setOnClickListener { Readiness.fixNext(this) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        handler.post(ticker)
    }

    override fun onPause() {
        handler.removeCallbacks(ticker)
        super.onPause()
    }

    private fun openEdit(id: Int) {
        startActivity(Intent(this, EditAlarmActivity::class.java).putExtra(EditAlarmActivity.EXTRA_ID, id))
    }

    private fun refresh() {
        val list = AlarmStore.all(this).sortedBy { it.hour * 60 + it.minute }
        alarmAdapter.submit(list)
        empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        banner.visibility = if (Readiness.permissionsOk(this)) View.GONE else View.VISIBLE
        updateNext()
    }

    private fun toggle(alarm: Alarm, on: Boolean) {
        val updated = alarm.copy(enabled = on).armed()
        AlarmStore.upsert(this, updated)
        if (on) {
            AlarmScheduler.schedule(this, updated)
            val t = AlarmScheduler.triggerTime(updated)
            Toast.makeText(
                this,
                getString(R.string.rings_in, Fmt.duration(t - System.currentTimeMillis())),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            AlarmScheduler.cancel(this, alarm.id)
        }
        refresh()
    }

    private fun updateNext() {
        val now = System.currentTimeMillis()
        val next = AlarmStore.all(this)
            .filter { it.enabled }
            .mapNotNull { a ->
                val t = AlarmScheduler.triggerTime(a)
                if (t > now) Pair(a, t) else null
            }
            .minByOrNull { it.second }
        nextInfo.text = if (next == null) {
            getString(R.string.next_none)
        } else {
            getString(
                R.string.next_alarm,
                Fmt.DAY_SHORT[Fmt.dayIndex(next.second)],
                Fmt.time(next.first.hour, next.first.minute),
                Fmt.duration(next.second - now)
            )
        }
    }
}
