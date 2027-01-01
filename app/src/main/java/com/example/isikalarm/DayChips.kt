package com.example.isikalarm

import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.TextView
import androidx.core.content.ContextCompat

/** Gün düğmeleri ve seçenek düğmeleri için ortak görünüm yardımcıları. */
object DayChips {

    fun dp(ctx: Context, v: Int): Int = (v * ctx.resources.displayMetrics.density).toInt()

    /** Alarm kartındaki küçük yuvarlak gün etiketi. */
    fun circle(ctx: Context, text: String, on: Boolean): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.gravity = Gravity.CENTER
        tv.textSize = 11f
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.includeFontPadding = false
        styleCircle(tv, on)
        return tv
    }

    fun styleCircle(v: TextView, on: Boolean) {
        v.setBackgroundResource(if (on) R.drawable.bg_day_on else R.drawable.bg_day_off)
        v.setTextColor(ContextCompat.getColor(v.context, if (on) R.color.on_primary else R.color.muted))
    }

    /** Düzenleme ekranındaki yuvarlatılmış dikdörtgen düğme. */
    fun pill(ctx: Context, text: String, on: Boolean, textSp: Float): TextView {
        val tv = TextView(ctx)
        tv.text = text
        tv.gravity = Gravity.CENTER
        tv.textSize = textSp
        tv.typeface = Typeface.DEFAULT_BOLD
        tv.maxLines = 1
        tv.isClickable = true
        tv.isFocusable = true
        stylePill(tv, on)
        return tv
    }

    fun stylePill(v: TextView, on: Boolean) {
        v.setBackgroundResource(if (on) R.drawable.bg_pill_on else R.drawable.bg_pill_off)
        v.setTextColor(ContextCompat.getColor(v.context, if (on) R.color.on_primary else R.color.muted))
    }
}
