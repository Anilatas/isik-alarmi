package com.example.isikalarm

/**
 * Servis ile alarm ekranı arasında paylaşılan anlık durum (aynı process içinde).
 * Ekran bu değerleri periyodik okuyor.
 */
object AlarmState {
    @Volatile var active: Boolean = false
    @Volatile var hasSensor: Boolean = true

    /** Servis başladıktan sonra sensörden en az bir okuma geldi mi? */
    @Volatile var gotReading: Boolean = false
    @Volatile var lux: Float = 0f
    @Volatile var thresholdLux: Float = 150f

    /** Işık eşiğin üstünde kesintisiz geçen süre (ms) ve gereken süre. */
    @Volatile var progressMs: Long = 0L
    @Volatile var holdMs: Long = 30_000L

    @Volatile var label: String = ""
    @Volatile var timeText: String = ""
}
