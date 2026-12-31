package com.example.isikalarm

/**
 * Servis ile ekran arasında paylaşılan anlık durum (aynı process içinde).
 * Prototip için basit tutuldu; ekran bu değerleri periyodik okuyor.
 */
object AlarmState {
    @Volatile var active: Boolean = false
    @Volatile var hasSensor: Boolean = true
    @Volatile var lux: Float = 0f

    /** Servis başladıktan sonra sensörden en az bir okuma geldi mi? */
    @Volatile var gotReading: Boolean = false
    @Volatile var thresholdLux: Float = 150f

    /** Işık eşiğin üstünde kesintisiz geçen süre (ms). */
    @Volatile var progressMs: Long = 0L
}
