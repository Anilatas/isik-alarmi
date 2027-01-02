package com.example.isikalarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns

/** Alarm melodisi seçimi ve çalma yardımcıları. */
object Sound {

    fun defaultUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

    /** Seçili melodinin okunabilir adı. */
    fun title(c: Context): String {
        val saved = Prefs.tone(c) ?: return c.getString(R.string.tone_default)
        val uri = Uri.parse(saved)
        return try {
            val auth = uri.authority.orEmpty()
            val isSystem = auth == "media" || auth == "settings"
            val name = if (isSystem) null else
                c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            name ?: RingtoneManager.getRingtone(c, uri).getTitle(c)
        } catch (e: Exception) {
            c.getString(R.string.tone_default)
        }
    }

    private fun build(c: Context, uri: Uri, vol: Float): MediaPlayer {
        val mp = MediaPlayer()
        try {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setDataSource(c, uri)
            mp.isLooping = true
            mp.setVolume(vol, vol)
            mp.prepare()
            return mp
        } catch (e: Exception) {
            mp.release()
            throw e
        }
    }

    /**
     * Seçili melodiyle çalar hazırlar. Dosya silinmiş/açılamıyorsa varsayılan sese döner.
     * Döndürülen player henüz başlatılmamıştır. Ikinci değer: seçili ses açılamadı mı?
     */
    fun create(c: Context, vol: Float): Pair<MediaPlayer, Boolean> {
        val saved = Prefs.tone(c)
        if (saved != null) {
            try {
                return Pair(build(c, Uri.parse(saved), vol), false)
            } catch (e: Exception) {
                // varsayılana düş
            }
        }
        return Pair(build(c, defaultUri(), vol), saved != null)
    }
}
