package com.example.isikalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator

/**
 * Alarmı çalan ön plan servisi. Aynı zamanda ışık sensörünü dinler:
 * ışık eşiğin üstünde kesintisiz süre boyunca kalırsa alarmı kapatır,
 * ışık varken sesi kısar, ışık yokken ayarlanan sesle çalar.
 */
class AlarmService : Service(), SensorEventListener {

    companion object {
        const val ACTION_STOP = "com.example.isikalarm.STOP"
        const val EXTRA_LABEL = "label"
        const val EXTRA_TIME = "time"
        private const val CHANNEL_ID = "alarm"
        private const val NOTIF_ID = 1
        private const val TICK_MS = 250L

        fun start(context: Context, label: String, time: String) {
            context.startForegroundService(
                Intent(context, AlarmService::class.java)
                    .putExtra(EXTRA_LABEL, label)
                    .putExtra(EXTRA_TIME, time)
            )
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, AlarmService::class.java).setAction(ACTION_STOP)
            )
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var sensorManager: SensorManager? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var aboveSince = -1L
    private var running = false

    private var holdMs = 30_000L
    private var loudVol = 1f
    private var cutFrac = 0.4f
    private var curVol = 1f

    /**
     * Işık sensörü sadece değer değişince olay üretir. Işık sabit kalırsa olay gelmez;
     * bu yüzden son değeri saklayıp zamanlayıcıyla düzenli kontrol ediyoruz.
     */
    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            val now = SystemClock.elapsedRealtime()
            val above = AlarmState.hasSensor && AlarmState.gotReading &&
                AlarmState.lux >= AlarmState.thresholdLux

            // Işık varken ses kısılır, ışık yokken veya gidince ayarlanan sese döner (yumuşak geçişle).
            val target = if (above) loudVol * (1f - cutFrac) else loudVol
            curVol += (target - curVol) * 0.3f
            player?.setVolume(curVol, curVol)

            if (above) {
                if (aboveSince < 0) aboveSince = now
                AlarmState.progressMs = now - aboveSince
                if (AlarmState.progressMs >= holdMs) {
                    dismiss()
                    return
                }
            } else {
                // Eşiğin altına düştü: sayaç sıfırlanır.
                aboveSince = -1L
                AlarmState.progressMs = 0L
            }
            handler.postDelayed(this, TICK_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            dismiss()
            return START_NOT_STICKY
        }
        if (running) return START_NOT_STICKY
        running = true

        AlarmState.label = intent?.getStringExtra(EXTRA_LABEL).orEmpty()
        AlarmState.timeText = intent?.getStringExtra(EXTRA_TIME).orEmpty()

        // Önceki alarmdan kalan eski ışık değeri sayacı yanlışlıkla başlatmasın.
        AlarmState.lux = 0f
        AlarmState.gotReading = false

        holdMs = Prefs.holdMs(this)
        loudVol = Prefs.volume(this) / 100f
        cutFrac = Prefs.cut(this) / 100f
        curVol = loudVol

        startForegroundCompat()
        acquireWakeLock()
        startSound()
        startVibration()
        startLightSensor()

        AlarmState.thresholdLux = Prefs.thresholdLux(this)
        AlarmState.holdMs = holdMs
        AlarmState.progressMs = 0L
        AlarmState.active = true
        aboveSince = -1L
        handler.post(tick)

        // Ekranı aç. (Kilit ekranında tam ekran bildirimi de aynı işi yapar.)
        startActivity(
            Intent(this, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return START_NOT_STICKY
    }

    private fun startForegroundCompat() {
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel),
                NotificationManager.IMPORTANCE_HIGH
            ).apply { setSound(null, null) }
        )
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, AlarmActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val text = if (AlarmState.label.isBlank()) getString(R.string.notif_text) else AlarmState.label
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(getString(R.string.wake_up))
            .setContentText(text)
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(openIntent, true)
            .setContentIntent(openIntent)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIF_ID, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIF_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(PowerManager::class.java)
        // Ekran kapalıyken CPU uyumasın; böylece ışık sensörü okumaları ve sayaç durmaz.
        // 30 dakika sonra güvenlik için kendiliğinden bırakılır.
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "isikalarm:alarm").apply {
            acquire(30 * 60 * 1000L)
        }
    }

    private fun startSound() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            setDataSource(this@AlarmService, uri)
            isLooping = true
            setVolume(loudVol, loudVol)
            prepare()
            start()
        }
    }

    private fun startVibration() {
        vibrator = getSystemService(Vibrator::class.java)
        vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0))
    }

    private fun startLightSensor() {
        val sm = getSystemService(SensorManager::class.java)
        sensorManager = sm
        val light = sm.getDefaultSensor(Sensor.TYPE_LIGHT)
        if (light == null) {
            AlarmState.hasSensor = false
            return
        }
        AlarmState.hasSensor = true
        sm.registerListener(this, light, SensorManager.SENSOR_DELAY_NORMAL)
    }

    override fun onSensorChanged(event: SensorEvent) {
        AlarmState.lux = event.values[0]
        AlarmState.gotReading = true
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    private fun dismiss() {
        running = false
        handler.removeCallbacksAndMessages(null)
        sensorManager?.unregisterListener(this)
        player?.run {
            runCatching { stop() }
            release()
        }
        player = null
        vibrator?.cancel()
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
        AlarmState.active = false
        AlarmState.progressMs = 0L
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (running) dismiss()
        super.onDestroy()
    }
}
