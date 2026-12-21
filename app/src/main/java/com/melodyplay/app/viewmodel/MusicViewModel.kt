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
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import com.melodyplay.app.data.MusicRepository
import com.melodyplay.app.data.Song
import com.melodyplay.app.service.MusicService
import java.util.concurrent.Executors

class MusicViewModel(app: Application) : AndroidViewModel(app) {
    val allSongs = MutableLiveData<List<Song>>(emptyList())
    val filteredSongs = MutableLiveData<List<Song>>(emptyList())
    val currentSong get() = MusicService.currentSong
    val isPlaying get() = MusicService.isPlaying
    val position get() = MusicService.position
    val duration get() = MusicService.duration
    val volume get() = MusicService.volume
    val maxVolume get() = MusicService.maxVolume
    val isShuffle get() = MusicService.isShuffle
    val repeatMode get() = MusicService.repeatMode

    init { loadSongs() }

    fun loadSongs() {
        Executors.newSingleThreadExecutor().execute {
            val s = MusicRepository(getApplication()).getAllSongs()
            allSongs.postValue(s); filteredSongs.postValue(s)
        }
    }
    fun playSong(song: Song) {
        MusicService.setPlaylist(allSongs.value ?: listOf(song))
        MusicService.playSong(getApplication(), song)
        try { getApplication<Application>().startService(Intent(getApplication(), MusicService::class.java)) } catch (e: Exception) {}
    }
    fun togglePlayPause() = MusicService.togglePlayPause()
    fun seekTo(ms: Long) = MusicService.seekTo(ms)
    fun setVolume(v: Int) = MusicService.setVolume(getApplication(), v)
    fun playNext() = MusicService.next()
    fun playPrevious() = MusicService.previous()
    fun toggleShuffle() = MusicService.toggleShuffle()
    fun toggleRepeat() = MusicService.toggleRepeat()
    fun searchSongs(q: String) {
        val list = allSongs.value ?: emptyList()
        filteredSongs.value = if (q.isBlank()) list else list.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }
}
