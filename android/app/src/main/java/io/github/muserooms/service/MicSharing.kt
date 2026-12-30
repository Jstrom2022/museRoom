package io.github.muserooms.service

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import io.github.muserooms.compat.CompatAudio

/** The microphone and the other apps on the device: whether one of them has it now, and when it comes back. */
internal class MicSharing(context: Context) {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val comeback = MicComeback()
    private var checkedAt = -CHECK_MS
    private var last = false

    init {
        val main = Handler(Looper.getMainLooper())
        CompatAudio.registerRecordingMonitor(audio, main, comeback::recordings)
        comeback.muted(audio.isMicrophoneMute)
        CompatAudio.registerMicMuteReceiver(context, audio, main, comeback::muted)
    }

    /** Whether Android silences a recording so that another app can use the microphone. */
    fun taken(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (now - checkedAt < CHECK_MS) return last
        checkedAt = now
        last = CompatAudio.isMicClientSilenced(audio)
        return last
    }

    /** True once after the microphone came back: it is opened anew, as not every device gives the old recording its sound again. */
    fun cameBack(): Boolean = comeback.take()

    private companion object {
        /** Shorter than the silence that counts as muted, so a stale answer cannot look like one. */
        const val CHECK_MS = 300L
    }
}

/** Notices the end of what kept the microphone from this app: another app's recording, or the device's own mute. */
internal class MicComeback {
    private var shared = false
    private var muted = false
    private var back = false

    /** How many recordings go on, this app's one included. */
    @Synchronized
    fun recordings(count: Int) {
        if (shared && count <= 1) back = true
        shared = count > 1
    }

    @Synchronized
    fun muted(now: Boolean) {
        if (muted && !now) back = true
        muted = now
    }

    @Synchronized
    fun take(): Boolean = back.also { back = false }
}
