package io.github.muserooms.compat

import android.annotation.TargetApi
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.media.AudioRecordingConfiguration
import android.os.Build
import android.os.Handler

/**
 * Isolates API 24+/26+/28+/29+ AudioManager callbacks and queries so Android 6.0 (API 23)
 * loads MicSharing, MusicSound, and CallVolume without missing-class errors.
 */
internal object CompatAudio {
    fun registerRecordingMonitor(audio: AudioManager, handler: Handler, onCount: (Int) -> Unit) {
        if (Build.VERSION.SDK_INT >= 24) {
            Api24.registerRecording(audio, handler, onCount)
        }
    }

    fun isMicClientSilenced(audio: AudioManager): Boolean =
        if (Build.VERSION.SDK_INT >= 29) Api29.isClientSilenced(audio) else false

    fun registerMicMuteReceiver(context: Context, audio: AudioManager, handler: Handler, onMuted: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT < 28) return
        context.registerReceiver(object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = onMuted(audio.isMicrophoneMute)
        }, IntentFilter(Api28.ACTION_MICROPHONE_MUTE_CHANGED), null, handler)
    }

    fun registerPlaybackMonitor(audio: AudioManager, handler: Handler, onMediaPlaying: (Boolean) -> Unit) {
        if (Build.VERSION.SDK_INT >= 26) {
            Api26.registerPlayback(audio, handler, onMediaPlaying)
        }
    }

    fun streamMinVolume(audio: AudioManager, stream: Int, fallback: Int = 0): Int =
        if (Build.VERSION.SDK_INT >= 28) Api28.streamMinVolume(audio, stream) else fallback

    fun streamVolumeDb(audio: AudioManager, stream: Int, index: Int, deviceType: Int): Float? =
        if (Build.VERSION.SDK_INT >= 28) Api28.streamVolumeDb(audio, stream, index, deviceType) else null

    @TargetApi(24)
    private object Api24 {
        fun registerRecording(audio: AudioManager, handler: Handler, onCount: (Int) -> Unit) {
            audio.registerAudioRecordingCallback(object : AudioManager.AudioRecordingCallback() {
                override fun onRecordingConfigChanged(configs: List<AudioRecordingConfiguration>) =
                    onCount(configs.size)
            }, handler)
        }
    }

    @TargetApi(26)
    private object Api26 {
        fun registerPlayback(audio: AudioManager, handler: Handler, onMediaPlaying: (Boolean) -> Unit) {
            fun follow(playing: List<AudioPlaybackConfiguration>) {
                val now = playing.any {
                    it.audioAttributes.usage == AudioAttributes.USAGE_MEDIA &&
                        it.audioAttributes.contentType == AudioAttributes.CONTENT_TYPE_UNKNOWN
                }
                onMediaPlaying(now)
            }
            audio.registerAudioPlaybackCallback(object : AudioManager.AudioPlaybackCallback() {
                override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) = follow(configs)
            }, handler)
            follow(audio.activePlaybackConfigurations)
        }
    }

    @TargetApi(28)
    private object Api28 {
        const val ACTION_MICROPHONE_MUTE_CHANGED = AudioManager.ACTION_MICROPHONE_MUTE_CHANGED
        fun streamMinVolume(audio: AudioManager, stream: Int): Int = audio.getStreamMinVolume(stream)
        fun streamVolumeDb(audio: AudioManager, stream: Int, index: Int, deviceType: Int): Float? =
            runCatching { audio.getStreamVolumeDb(stream, index, deviceType) }.getOrNull()?.takeUnless { it.isNaN() }
    }

    @TargetApi(29)
    private object Api29 {
        fun isClientSilenced(audio: AudioManager): Boolean =
            runCatching { audio.activeRecordingConfigurations.any { it.isClientSilenced } }.getOrDefault(false)
    }
}
