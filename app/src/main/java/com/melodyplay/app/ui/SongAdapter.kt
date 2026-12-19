/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      SongAdapter.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Adapter del RecyclerView de la Biblioteca. Muestra cada
 *                cancion con portada, titulo y artista. Usa ListAdapter
 *                con DiffUtil para actualizaciones eficientes.
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.melodyplay.app.R
import com.melodyplay.app.data.Song
import com.melodyplay.app.databinding.ItemSongBinding

/** Adapter de la lista de canciones. onClick se ejecuta al tocar una fila. */
class SongAdapter(private val onClick: (Song) -> Unit) :
    ListAdapter<Song, SongAdapter.SongViewHolder>(SongDiffCallback()) {

    /** ViewHolder de una fila de cancion. */
    inner class SongViewHolder(val binding: ItemSongBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(song: Song) {
            binding.tvTitle.text = song.title
            binding.tvArtist.text = "${song.artist} • ${song.album}"
            Glide.with(binding.root.context)
                .load(song.albumArtUri)
                .placeholder(R.drawable.ic_music_note)
                .into(binding.ivArt)
            binding.root.setOnClickListener { onClick(song) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SongViewHolder {
        val binding = ItemSongBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SongViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SongViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    /** DiffUtil para comparar canciones por id y contenido. */
    class SongDiffCallback : DiffUtil.ItemCallback<Song>() {
        override fun areItemsTheSame(old: Song, new: Song) = old.id == new.id
        override fun areContentsTheSame(old: Song, new: Song) = old == new
    }
}
