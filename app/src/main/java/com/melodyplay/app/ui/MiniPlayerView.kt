//*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MiniPlayerView.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Vista personalizada del MiniPlayer persistente. Muestra
 *                portada, titulo, artista y boton play/pause.
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import com.bumptech.glide.Glide
import com.melodyplay.app.R
import com.melodyplay.app.data.Song
import com.melodyplay.app.databinding.ViewMiniPlayerBinding

/** MiniPlayer fijo en la parte inferior de la pantalla. */
class MiniPlayerView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : ConstraintLayout(context, attrs) {

    private val binding = ViewMiniPlayerBinding.inflate(LayoutInflater.from(context), this, true)

    init {
        background = context.getDrawable(R.drawable.mini_player_bg)
        elevation = 8f
    }

    /** Refresca la informacion mostrada segun la cancion y su estado. */
    fun updateSong(song: Song?, isPlaying: Boolean) {
        song ?: return
        binding.tvTitle.text = song.title
        binding.tvArtist.text = song.artist
        Glide.with(context)
            .load(song.albumArtUri)
            .placeholder(R.drawable.ic_music_note)
            .into(binding.ivArt)
        binding.btnToggle.setImageResource(
            if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        )
        visibility = View.VISIBLE
    }
}
