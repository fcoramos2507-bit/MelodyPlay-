/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MusicService.kt
 *  AUTOR:        jfcore
 *  VERSION:      2.0
 *  DESCRIPCION:  Servicio de reproduccion. El MediaPlayer vive en el companion
 *                (MusicPlayer) para que el ViewModel lo controle sin bind.
 *                Maneja content:// (MediaStore) y file:// (explorador local).
 * =========================================================================
 */
package com.melodyplay.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.lifecycle.MutableLiveData
import com.melodyplay.app.data.Song

enum class RepeatMode { OFF, ALL, ONE }

class MusicService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() { MusicPlayer.release(); super.onDestroy() }

    companion object MusicPlayer {
        private var player: MediaPlayer? = null
        private val handler = Handler(Looper.getMainLooper())
        private val ticker = object : Runnable {
            override fun run() {
                player?.let { if (it.isPlaying) position.postValue(it.currentPosition.toLong()) }
                handler.postDelayed(this, 500)
            }
        }
        private var playlist: List<Song> = emptyList()
        private var index = -1
        private var appCtx: Context? = null

        val currentSong = MutableLiveData<Song?>(null)
        val isPlaying = MutableLiveData(false)
        val position = MutableLiveData(0L)
        val duration = MutableLiveData(0L)
        val volume = MutableLiveData(0)
        val maxVolume = MutableLiveData(100)
        val isShuffle = MutableLiveData(false)
        val repeatMode = MutableLiveData(RepeatMode.OFF)

        fun setPlaylist(songs: List<Song>) { if (songs.isNotEmpty()) playlist = songs }

        fun playSong(context: Context, song: Song) {
            appCtx = context.applicationContext
            val i = playlist.indexOfFirst { it.path == song.path || it.id == song.id }
            if (i >= 0) index = i else { playlist = listOf(song); index = 0 }
            startPlayback()
        }

        private fun startPlayback() {
            val ctx = appCtx ?: return
            val song = playlist.getOrNull(index) ?: return
            player?.release()
            player = MediaPlayer().apply {
                try {
                    setDataSource(ctx, song.uri)
                    setOnPreparedListener { mp ->
                        duration.postValue(mp.duration.toLong())
                        mp.start()
                        isPlaying.postValue(true)
                        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        maxVolume.postValue(am.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
                        volume.postValue(am.getStreamVolume(AudioManager.STREAM_MUSIC))
                        handler.removeCallbacks(ticker)
                        handler.post(ticker)
                    }
                    setOnCompletionListener { onTrackComplete() }
                    prepareAsync()
                } catch (e: Exception) { e.printStackTrace() }
            }
            currentSong.postValue(song)
        }

        fun togglePlayPause() {
            player?.let {
                if (it.isPlaying) { it.pause(); isPlaying.postValue(false) }
                else { it.start(); isPlaying.postValue(true) }
            }
        }
        fun seekTo(ms: Long) { player?.seekTo(ms.toInt()) }
        fun setVolume(context: Context, v: Int) {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                .setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
            volume.postValue(v)
        }
        fun next() {
            if (playlist.isEmpty()) return
            index = if (isShuffle.value == true) playlist.indices.random() else (index + 1) % playlist.size
            startPlayback()
        }
        fun previous() {
            if (playlist.isEmpty()) return
            index = if (index - 1 < 0) playlist.size - 1 else index - 1
            startPlayback()
        }
        fun toggleShuffle() { isShuffle.postValue(!(isShuffle.value ?: false)) }
        fun toggleRepeat() {
            repeatMode.postValue(when (repeatMode.value) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                else -> RepeatMode.OFF
            })
        }

        private fun onTrackComplete() {
            when (repeatMode.value) {
                RepeatMode.ONE -> { player?.seekTo(0); player?.start() }
                RepeatMode.ALL -> next()
                else -> if (index < playlist.size - 1) next() else isPlaying.postValue(false)
            }
        }

        fun release() { player?.release(); player = null; handler.removeCallbacks(ticker) }
    }
}
