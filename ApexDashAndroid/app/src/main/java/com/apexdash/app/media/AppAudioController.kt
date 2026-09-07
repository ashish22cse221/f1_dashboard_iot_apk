package com.apexdash.app.media

import android.content.Context
import android.media.MediaPlayer
import com.apexdash.app.R

class AppAudioController(private val context: Context) {
    private val tracks = intArrayOf(R.raw.bgm_1, R.raw.bgm_2)
    private var trackIndex = 0
    private var player: MediaPlayer? = null
    private var soundEnabled = true
    private var foreground = false
    private var introPlaying = true

    fun setSoundEnabled(enabled: Boolean) {
        soundEnabled = enabled
        syncPlayback()
    }

    fun setForeground(value: Boolean) {
        foreground = value
        syncPlayback()
    }

    fun setIntroPlaying(value: Boolean) {
        introPlaying = value
        syncPlayback()
    }

    fun release() {
        player?.release()
        player = null
    }

    private fun syncPlayback() {
        if (!soundEnabled || !foreground || introPlaying) {
            player?.takeIf { it.isPlaying }?.pause()
            return
        }
        val current = player ?: createPlayer().also { player = it }
        current?.takeIf { !it.isPlaying }?.start()
    }

    private fun createPlayer(): MediaPlayer? {
        val mediaPlayer = MediaPlayer.create(context, tracks[trackIndex]) ?: return null
        mediaPlayer.setVolume(0.3f, 0.3f)
        mediaPlayer.setOnCompletionListener {
            it.release()
            player = null
            trackIndex = (trackIndex + 1) % tracks.size
            syncPlayback()
        }
        mediaPlayer.setOnErrorListener { failedPlayer, _, _ ->
            failedPlayer.release()
            player = null
            trackIndex = (trackIndex + 1) % tracks.size
            syncPlayback()
            true
        }
        return mediaPlayer
    }
}
