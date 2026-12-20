/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MusicService.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Servicio en primer plano que reproduce la musica. Gestiona
 *                MediaPlayer, ecualizador de 5 bandas, MediaSession (para
 *                auriculares/Bluetooth/Android Auto) y la notificacion
 *                persistente con botones play/next/prev.
 * =========================================================================
 */
package com.melodyplay.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.data.Song

/** Modos de repeticion disponibles. */
enum class RepeatMode { OFF, ALL, ONE }

/** Servicio en primer plano para reproduccion de musica en segundo plano. */
class MusicService : Service(), MediaPlayer.OnCompletionListener, MediaPlayer.OnPreparedListener {

    private val binder = MusicBinder()
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var currentSong: Song? = null
    private var songList: List<Song> = emptyList()
    private var shuffledList: List<Song> = emptyList()
    private var currentIndex: Int = -1
    private var isPrepared = false

    var shuffleEnabled: Boolean = false
        private set
    var repeatMode: RepeatMode = RepeatMode.OFF
        private set

    private lateinit var mediaSession: MediaSessionCompat

    /** Binder que expone el servicio a la Activity/ViewModel. */
    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        initMediaSession()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotification())
        return START_STICKY
    }

    /** Crea la MediaSession para controles externos (Bluetooth, auriculares). */
    private fun initMediaSession() {
        mediaSession = MediaSessionCompat(this, "MelodyPlaySession").apply {
            setFlags(MediaSessionCompat.FLAG_HANDLES_MEDIA_BUTTONS or
                    MediaSessionCompat.FLAG_HANDLES_TRANSPORT_CONTROLS)
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() = play()
                override fun onPause() = pause()
                override fun onSkipToNext() = playNext()
                override fun onSkipToPrevious() = playPrevious()
                override fun onStop() { pause(); stopSelf() }
                override fun onSeekTo(pos: Long) = seekTo(pos.toInt())
            })
            isActive = true
        }
    }

    /** Crea el canal de notificacion (obligatorio en Android 8+). */
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "music_channel", "Reproduccion de musica",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Construye la notificacion con estilo MediaStyle y botones de control. */
    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val playPauseAction = if (mediaPlayer?.isPlaying == true) {
            NotificationCompat.Action(R.drawable.ic_play, "Play",
                buildMediaButtonIntent(PlaybackStateCompat.ACTION_PAUSE))
        } else {
            NotificationCompat.Action(R.drawable.ic_pause, "Pause",
                buildMediaButtonIntent(PlaybackStateCompat.ACTION_PLAY))
        }

        val nextAction = NotificationCompat.Action(R.drawable.ic_skip_next, "Siguiente",
            buildMediaButtonIntent(PlaybackStateCompat.ACTION_SKIP_TO_NEXT))
        val prevAction = NotificationCompat.Action(R.drawable.ic_skip_previous, "Anterior",
            buildMediaButtonIntent(PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS))

        val bitmap = loadAlbumBitmap()

        val builder = NotificationCompat.Builder(this, "music_channel")
            .setContentTitle(currentSong?.title ?: "MelodyPlay")
            .setContentText(currentSong?.artist ?: "")
            .setSmallIcon(R.drawable.ic_music_note)
            .setContentIntent(pendingIntent)
            .setOngoing(mediaPlayer?.isPlaying == true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0, 1, 2)
                    .setShowCancelButton(true)
            )

        if (bitmap != null) builder.setLargeIcon(bitmap)
        return builder.build()
    }

    private fun buildMediaButtonIntent(action: Long): PendingIntent {
        val intent = Intent(android.media.AudioManager.ACTION_AUDIO_BROADCAST)
        return PendingIntent.getBroadcast(this, action.toInt(), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun loadAlbumBitmap(): Bitmap? {
        val song = currentSong ?: return null
        val artUri = song.albumArtUri ?: return null
        return try {
            contentResolver.openInputStream(artUri)?.use { BitmapFactory.decodeStream(it) }
        } catch (e: Exception) { null }
    }

    fun setSongList(songs: List<Song>) { songList = songs; reshuffleIfNeeded() }

    private fun reshuffleIfNeeded() {
        if (shuffleEnabled) shuffledList = songList.shuffled()
    }

    fun setShuffle(enabled: Boolean) { shuffleEnabled = enabled; reshuffleIfNeeded() }

    fun setRepeatMode(mode: RepeatMode) { repeatMode = mode }

    /** Carga y reproduce una cancion (libera el reproductor anterior). */
    fun playSong(song: Song) {
        currentSong = song
        val list = if (shuffleEnabled) shuffledList else songList
        currentIndex = list.indexOf(song)
        isPrepared = false

        mediaPlayer?.release()
        equalizer?.release()

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setDataSource(this@MusicService, song.uri)
            setOnPreparedListener(this@MusicService)
            setOnCompletionListener(this@MusicService)
            prepareAsync()
        }
    }

    /** Callback: MediaPlayer listo -> inicia reproduccion y crea el ecualizador. */
    override fun onPrepared(mp: MediaPlayer?) {
        isPrepared = true
        try {
            equalizer = Equalizer(0, mp?.audioSessionId ?: 0).apply { enabled = true }
        } catch (e: Exception) { equalizer = null }
        mp?.start()
        updateMediaSession()
        updateNotification()
    }

    /** Callback: fin de cancion -> aplica logica de repeticion. */
    override fun onCompletion(mp: MediaPlayer?) {
        when (repeatMode) {
            RepeatMode.ONE -> currentSong?.let { playSong(it) }
            RepeatMode.ALL, RepeatMode.OFF -> {
                val list = if (shuffleEnabled) shuffledList else songList
                if (currentIndex < list.size - 1) playNext()
                else if (repeatMode == RepeatMode.ALL) { currentIndex = -1; playNext() }
                else pause()
            }
        }
    }

    fun play() {
        if (isPrepared) { mediaPlayer?.start(); updateMediaSession(); updateNotification() }
    }

    fun pause() { mediaPlayer?.pause(); updateMediaSession(); updateNotification() }

    fun playNext() {
        val list = if (shuffleEnabled) shuffledList else songList
        if (list.isEmpty()) return
        currentIndex = (currentIndex + 1) % list.size
        playSong(list[currentIndex])
    }

    /** Anterior: si paso >3s, reinicia la cancion actual. */
    fun playPrevious() {
        val list = if (shuffleEnabled) shuffledList else songList
        if (list.isEmpty()) return
        if (getCurrentPosition() > 3000) { seekTo(0); return }
        currentIndex = if (currentIndex - 1 < 0) list.size - 1 else currentIndex - 1
        playSong(list[currentIndex])
    }

    fun seekTo(positionMs: Int) {
        if (isPrepared) mediaPlayer?.seekTo(positionMs)
        updateMediaSession()
    }

    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDuration(): Int = if (isPrepared) mediaPlayer?.duration ?: 0 else 0
    fun isPlaying(): Boolean = mediaPlayer?.isPlaying == true
    fun getCurrentSong(): Song? = currentSong

    // ==================== ECUALIZADOR ====================
    fun getEqualizerBands(): Short = equalizer?.numberOfBands ?: 0
    fun getBandLevelRange(): ShortArray? = equalizer?.bandLevelRange
    fun getBandCenterFreq(band: Short): Int = equalizer?.getCenterFreq(band) ?: 0
    fun setBandLevel(band: Short, level: Short) { equalizer?.setBandLevel(band, level) }
    fun getBandLevel(band: Short): Short = equalizer?.getBandLevel(band) ?: 0

    // ==================== VOLUMEN ====================
    fun setVolume(left: Float, right: Float) { mediaPlayer?.setVolume(left, right) }

    fun getSystemVolume(): Int {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        return am.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    fun getMaxVolume(): Int {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        return am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
    }

    fun setSystemVolume(vol: Int) {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        am.setStreamVolume(AudioManager.STREAM_MUSIC, vol, 0)
    }

    /** Refresca estado y metadatos de la MediaSession. */
    private fun updateMediaSession() {
        val state = if (isPlaying()) PlaybackStateCompat.STATE_PLAYING
        else PlaybackStateCompat.STATE_PAUSED

        val stateBuilder = PlaybackStateCompat.Builder()
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_PLAY_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                PlaybackStateCompat.ACTION_SEEK_TO
            )
            .setState(state, getCurrentPosition().toLong(), 1.0f)

        mediaSession.setPlaybackState(stateBuilder.build())

        currentSong?.let { song ->
            val metadata = MediaMetadataCompat.Builder()
                .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song.title)
                .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, song.artist)
                .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, song.album)
                .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, song.duration)
                .build()
            mediaSession.setMetadata(metadata)
        }
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(1, buildNotification())
    }

    /** Libera todos los recursos al destruir el servicio. */
    override fun onDestroy() {
        mediaPlayer?.release()
        equalizer?.release()
        mediaSession.release()
        super.onDestroy()
    }
}
