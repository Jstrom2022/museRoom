package io.github.muserooms.service

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.util.Log
import io.github.muserooms.compat.CompatAudio

/**
 * Whether the phone's Bluetooth music sounds now, from Android's list of what plays. The list does not name the
 * apps, but the Bluetooth app's player has a kind that nothing in MuseRooms may use: music of no stated content.
 */
internal class MusicSound(context: Context, handler: Handler, private val onChange: () -> Unit) {
    private val prefs = context.getSharedPreferences("bluetooth_music", Context.MODE_PRIVATE)
    /** This device does show the music in the list: until it once did, silence there means nothing. */
    @Volatile private var shows = prefs.getBoolean(KEY, false)
    @Volatile private var sounding = false

    /** Null when it cannot be told. */
    val streaming: Boolean? get() = if (sounding) true else if (shows) false else null

    init {
        context.getSystemService(AudioManager::class.java)?.let { audio ->
            CompatAudio.registerPlaybackMonitor(audio, handler, ::follow)
        }
    }

    private fun follow(now: Boolean) {
        if (now == sounding) return
        sounding = now
        Log.i("MuseRoomsMusic", "the phone's music " + if (now) "sounds" else "is silent")
        if (now && !shows) {
            shows = true
            prefs.edit().putBoolean(KEY, true).apply()
        }
        onChange()
    }

    private companion object {
        const val KEY = "sound_heard"
    }
}
