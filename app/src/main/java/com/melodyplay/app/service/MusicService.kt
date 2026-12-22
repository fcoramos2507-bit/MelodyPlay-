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

/** Modos de repeticion disponibles. */
enum class RepeatMode { OFF, ALL, ONE }

/**
 * Servicio de reproduccion de audio.
 * Expone todos sus metodos a traves del companion object MusicPlayer
 * para que el ViewModel pueda controlarlo sin hacer bind al servicio.
 */
class MusicService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY
    override fun onDestroy() { MusicPlayer.release(); super.onDestroy() }

    companion object MusicPlayer {
        private var player: MediaPlayer? = null
        private val handler = Handler(Looper.getMainLooper())
        private val ticker = object : Runnable {
            override fun run() {
                player?.let { if (it.isPlaying) position.value = it.currentPosition.toLong() }
                handler.postDelayed(this, 500)
            }
        }
        private var playlist: List<Song> = emptyList()
        private var index = -1
        private var appCtx: Context? = null

        // LiveData expuestos al ViewModel
        val currentSong = MutableLiveData<Song?>(null)
        val isPlaying = MutableLiveData(false)
        val position = MutableLiveData(0L)
        val duration = MutableLiveData(0L)
        val volume = MutableLiveData(0)
        val maxVolume = MutableLiveData(100)
        val isShuffle = MutableLiveData(false)
        val repeatMode = MutableLiveData(RepeatMode.OFF)

        /** Asigna la lista de canciones para navegacion siguiente/anterior. */
        fun setPlaylist(songs: List<Song>) { if (songs.isNotEmpty()) playlist = songs }

        /** Inicia la reproduccion de una cancion dada. */
        fun playSong(context: Context, song: Song) {
            appCtx = context.applicationContext
            val i = playlist.indexOfFirst { it.path == song.path || it.id == song.id }
            if (i >= 0) index = i else { playlist = listOf(song); index = 0 }
            startPlayback()
        }

        /** Arranca el MediaPlayer con la cancion en el indice actual. */
        private fun startPlayback() {
            val ctx = appCtx ?: return
            val song = playlist.getOrNull(index) ?: return
            player?.release()
            player = MediaPlayer().apply {
                try {
                    setDataSource(ctx, song.uri)
                    setOnPreparedListener { mp ->
                        // FIX: calificar con MusicPlayer. porque estamos dentro de un lambda
                        MusicPlayer.duration.value = mp.duration.toLong()
                        mp.start()
                        MusicPlayer.isPlaying.value = true
                        val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                        MusicPlayer.maxVolume.value = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        MusicPlayer.volume.value = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                        handler.removeCallbacks(ticker)
                        handler.post(ticker)
                    }
                    setOnCompletionListener { onTrackComplete() }
                    prepareAsync()
                } catch (e: Exception) { e.printStackTrace() }
            }
            MusicPlayer.currentSong.value = song
        }

        /** Alterna entre play y pause. */
        fun togglePlayPause() {
            player?.let {
                if (it.isPlaying) { it.pause(); isPlaying.value = false }
                else { it.start(); isPlaying.value = true }
            }
        }

        /** Salta a una posicion en milisegundos. */
        fun seekTo(ms: Long) { player?.seekTo(ms.toInt()) }

        /** Ajusta el volumen del sistema. */
        fun setVolume(context: Context, v: Int) {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager)
                .setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
            volume.value = v
        }

        /** Siguiente cancion (aleatoria si shuffle esta activo). */
        fun next() {
            if (playlist.isEmpty()) return
            index = if (isShuffle.value == true) playlist.indices.random() else (index + 1) % playlist.size
            startPlayback()
        }

        /** Cancion anterior. */
        fun previous() {
            if (playlist.isEmpty()) return
            index = if (index - 1 < 0) playlist.size - 1 else index - 1
            startPlayback()
        }

        /** Activa o desactiva el modo aleatorio. */
        fun toggleShuffle() { isShuffle.value = !(isShuffle.value ?: false) }

        /** Rota entre OFF -> ALL -> ONE -> OFF. */
        fun toggleRepeat() {
            repeatMode.value = when (repeatMode.value) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                else -> RepeatMode.OFF
            }
        }

        /** Maneja el fin de pista segun el modo de repeticion. */
        private fun onTrackComplete() {
            when (repeatMode.value) {
                RepeatMode.ONE -> { player?.seekTo(0); player?.start() }
                RepeatMode.ALL -> next()
                else -> if (index < playlist.size - 1) next() else isPlaying.value = false
            }
        }

        /** Libera el MediaPlayer y detiene el ticker. */
        fun release() { player?.release(); player = null; handler.removeCallbacks(ticker) }
    }
}
