package com.example.isikalarm

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch

/** Ana ekrandaki alarm kartları. */
class AlarmAdapter(
    private val onClick: (Alarm) -> Unit,
    private val onToggle: (Alarm, Boolean) -> Unit
) : RecyclerView.Adapter<AlarmAdapter.VH>() {

    private var items: List<Alarm> = emptyList()

    fun submit(list: List<Alarm>) {
        items = list
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val time: TextView = v.findViewById(R.id.itemTime)
        val label: TextView = v.findViewById(R.id.itemLabel)
        val toggle: MaterialSwitch = v.findViewById(R.id.itemSwitch)
        val days: LinearLayout = v.findViewById(R.id.itemDays)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_alarm, parent, false))

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val alarm = items[position]
        val ctx = holder.itemView.context

        holder.time.text = Fmt.time(alarm.hour, alarm.minute)
        holder.label.text =
            if (alarm.label.isBlank()) ctx.getString(R.string.alarm_default_label) else alarm.label

        holder.days.removeAllViews()
        if (alarm.days == 0) {
            val once = TextView(ctx)
            once.text = ctx.getString(R.string.once)
            once.textSize = 13f
            once.setTextColor(ContextCompat.getColor(ctx, R.color.muted))
            holder.days.addView(once)
        } else {
            val size = DayChips.dp(ctx, 30)
            for (i in 0..6) {
                val chip = DayChips.circle(ctx, Fmt.DAY_2[i], alarm.repeatsOn(i))
                val lp = LinearLayout.LayoutParams(size, size)
                lp.marginEnd = DayChips.dp(ctx, 5)
                holder.days.addView(chip, lp)
            }
        }

        val alpha = if (alarm.enabled) 1f else 0.45f
        holder.time.alpha = alpha
        holder.label.alpha = alpha
        holder.days.alpha = alpha

        holder.toggle.setOnCheckedChangeListener(null)
        holder.toggle.isChecked = alarm.enabled
        holder.toggle.setOnCheckedChangeListener { _, checked -> onToggle(alarm, checked) }
        holder.itemView.setOnClickListener { onClick(alarm) }
    }
}
