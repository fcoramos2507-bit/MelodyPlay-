/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MusicViewModel.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  ViewModel (capa MVVM). Intermediario entre la UI y el
 *                MusicService. Expone el estado con LiveData (canciones,
 *                cancion actual, play/pause, posicion, letra, shuffle,
 *                repeticion, volumen, portada) y ejecuta las acciones.
 * =========================================================================
 */
package com.melodyplay.app.viewmodel

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.graphics.Bitmap
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.melodyplay.app.data.LrcLine
import com.melodyplay.app.data.LrcParser
import com.melodyplay.app.data.MusicRepository
import com.melodyplay.app.data.Song
import com.melodyplay.app.service.MusicService
import com.melodyplay.app.service.RepeatMode

/** ViewModel principal. Mantiene el estado observable de la app. */
class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MusicRepository(application)

    // ==================== ESTADO OBSERVABLE (LiveData) ====================
    private val _allSongs = MutableLiveData<List<Song>>(emptyList())
    val allSongs: LiveData<List<Song>> = _allSongs

    private val _filteredSongs = MutableLiveData<List<Song>>(emptyList())
    val filteredSongs: LiveData<List<Song>> = _filteredSongs

    private val _currentSong = MutableLiveData<Song?>()
    val currentSong: LiveData<Song?> = _currentSong

    private val _isPlaying = MutableLiveData(false)
    val isPlaying: LiveData<Boolean> = _isPlaying

    private val _position = MutableLiveData(0)
    val position: LiveData<Int> = _position

    private val _duration = MutableLiveData(0)
    val duration: LiveData<Int> = _duration

    private val _lyrics = MutableLiveData<List<LrcLine>>(emptyList())
    val lyrics: LiveData<List<LrcLine>> = _lyrics

    private val _shuffleEnabled = MutableLiveData(false)
    val shuffleEnabled: LiveData<Boolean> = _shuffleEnabled

    private val _repeatMode = MutableLiveData(RepeatMode.OFF)
    val repeatMode: LiveData<RepeatMode> = _repeatMode

    private val _albumArtBitmap = MutableLiveData<Bitmap?>()
    val albumArtBitmap: LiveData<Bitmap?> = _albumArtBitmap

    private val _volume = MutableLiveData(0)
    val volume: LiveData<Int> = _volume

    private val _maxVolume = MutableLiveData(15)
    val maxVolume: LiveData<Int> = _maxVolume

    // Referencia al servicio vinculado
    private var service: MusicService? = null
    private var bound = false

    // Conexion al MusicService (callback de vinculacion)
    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            val musicBinder = binder as MusicService.MusicBinder
            service = musicBinder.getService()
            bound = true
            // Sincronizar el estado inicial del servicio
            _currentSong.value = service?.getCurrentSong()
            _isPlaying.value = service?.isPlaying()
            _shuffleEnabled.value = service?.shuffleEnabled
            _repeatMode.value = service?.repeatMode
            _volume.value = service?.getSystemVolume()
            _maxVolume.value = service?.getMaxVolume()
        }
        override fun onServiceDisconnected(name: ComponentName?) { bound = false }
    }

    /** Inicia y vincula el MusicService. */
    fun bindService() {
        val context = getApplication<Application>()
        val intent = Intent(context, MusicService::class.java)
        context.startService(intent)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    /** Desvincula el servicio (no lo detiene). */
    fun unbindService() {
        if (bound) {
            getApplication<Application>().unbindService(connection)
            bound = false
        }
    }

    /** Carga todas las canciones del dispositivo. */
    fun loadSongs() {
        val loaded = repository.getAllSongs()
        _allSongs.value = loaded
        _filteredSongs.value = loaded
        service?.setSongList(loaded)
    }

    /** Filtra por titulo, artista o album. */
    fun searchSongs(query: String) {
        val q = query.trim().lowercase()
        _filteredSongs.value = if (q.isEmpty()) _allSongs.value
        else _allSongs.value?.filter {
            it.title.lowercase().contains(q) ||
            it.artist.lowercase().contains(q) ||
            it.album.lowercase().contains(q)
        }
    }

    /** Reproduce una cancion concreta y carga su letra/portada. */
    fun playSong(song: Song) {
        service?.playSong(song)
        _currentSong.value = song
        _isPlaying.value = true
        _lyrics.value = LrcParser.parse(song.path)
        loadAlbumArt(song)
    }

    /** Alterna play/pausa. */
    fun togglePlayPause() {
        if (_isPlaying.value == true) {
            service?.pause(); _isPlaying.value = false
        } else {
            service?.play(); _isPlaying.value = true
        }
    }

    /** Siguiente cancion. */
    fun next() { service?.playNext(); refreshFromService() }

    /** Cancion anterior. */
    fun previous() { service?.playPrevious(); refreshFromService() }

    /** Salta a una posicion (ms). */
    fun seek(positionMs: Int) {
        service?.seekTo(positionMs)
        _position.value = positionMs
    }

    /** Activa/desactiva el modo aleatorio. */
    fun toggleShuffle() {
        val newValue = !(_shuffleEnabled.value ?: false)
        service?.setShuffle(newValue)
        _shuffleEnabled.value = newValue
    }

    /** Cicla repeticion: OFF -> ALL -> ONE -> OFF. */
    fun cycleRepeatMode() {
        val current = _repeatMode.value ?: RepeatMode.OFF
        val next = when (current) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        service?.setRepeatMode(next)
        _repeatMode.value = next
    }

    /** Ajusta el volumen del sistema. */
    fun setVolume(vol: Int) {
        service?.setSystemVolume(vol)
        _volume.value = vol
    }

    /** Ajusta una banda del ecualizador. */
    fun setEqualizerBand(band: Short, level: Short) { service?.setBandLevel(band, level) }

    // Consultas del ecualizador expuestas a la UI
    fun getEqualizerBands(): Short = service?.getEqualizerBands() ?: 0
    fun getBandLevelRange(): ShortArray? = service?.getBandLevelRange()
    fun getBandCenterFreq(band: Short): Int = service?.getBandCenterFreq(band) ?: 0
    fun getBandLevel(band: Short): Short = service?.getBandLevel(band) ?: 0

    /** Refresca posicion/duracion (llamado por el timer de MainActivity). */
    fun updatePosition() {
        if (bound) {
            _position.value = service?.getCurrentPosition() ?: 0
            _duration.value = service?.getDuration()
        }
    }

    /** Vuelve a leer todo el estado desde el servicio. */
    private fun refreshFromService() {
        _currentSong.value = service?.getCurrentSong()
        _isPlaying.value = service?.isPlaying()
        _shuffleEnabled.value = service?.shuffleEnabled
        _repeatMode.value = service?.repeatMode
        _currentSong.value?.let {
            _lyrics.value = LrcParser.parse(it.path)
            loadAlbumArt(it)
        }
    }

    /** Carga el bitmap de la portada para extraer colores con Palette. */
    private fun loadAlbumArt(song: Song) {
        val uri = song.albumArtUri ?: run { _albumArtBitmap.value = null; return }
        try {
            val context = getApplication<Application>()
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                try {
                    context.contentResolver.openInputStream(uri)?.use {
                        val bmp = android.graphics.BitmapFactory.decodeStream(it)
                        _albumArtBitmap.value = bmp
                    }
                } catch (e: Exception) { _albumArtBitmap.value = null }
            }
        } catch (e: Exception) { _albumArtBitmap.value = null }
    }

    override fun onCleared() {
        super.onCleared()
        unbindService()
    }
}
