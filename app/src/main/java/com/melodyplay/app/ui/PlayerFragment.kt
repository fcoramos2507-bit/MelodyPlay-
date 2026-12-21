/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      PlayerFragment.kt
 *  AUTOR:        jfcore
 *  DESCRIPCION:  Reproductor completo con todos los controles: play/pause,
 *                anterior, siguiente, shuffle, repeat, barra de progreso,
 *                volumen, ecualizador y regreso al Home.
 * =========================================================================
*/
package com.melodyplay.app.ui
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.bumptech.glide.Glide
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.databinding.FragmentPlayerBinding
import com.melodyplay.app.service.RepeatMode
import com.melodyplay.app.viewmodel.MusicViewModel

class PlayerFragment : Fragment() {
    private var _b: FragmentPlayerBinding? = null
    private val b get() = _b!!
    private val vm: MusicViewModel by activityViewModels()
    private var seeking = false

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View { _b = FragmentPlayerBinding.inflate(i, c, false); return b.root }
    override fun onViewCreated(v: View, s: Bundle?) {
        b.btnBack.setOnClickListener { (activity as MainActivity).replaceFragment(HomeFragment()) }
        b.btnEqualizer.setOnClickListener { (activity as MainActivity).replaceFragment(EqualizerFragment()) }
        b.btnPlay.setOnClickListener { vm.togglePlayPause() }
        b.btnPrevious.setOnClickListener { vm.playPrevious() }
        b.btnNext.setOnClickListener { vm.playNext() }
        b.btnShuffle.setOnClickListener { vm.toggleShuffle() }
        b.btnRepeat.setOnClickListener { vm.toggleRepeat() }
        b.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {}
            override fun onStartTrackingTouch(s: SeekBar?) { seeking = true }
            override fun onStopTrackingTouch(s: SeekBar?) { seeking = false; vm.seekTo((s?.progress ?: 0) * 1000L) }
        })
        b.seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { if (u) vm.setVolume(p) }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        vm.currentSong.observe(viewLifecycleOwner) { song -> song ?: return@observe
            b.tvTitle.text = song.title; b.tvArtist.text = song.artist; b.tvAlbum.text = song.album
            Glide.with(this).load(song.albumArtUri).placeholder(R.drawable.ic_music_note).into(b.ivAlbumArt) }
        vm.duration.observe(viewLifecycleOwner) { d -> b.tvTotalTime.text = fmt(d); b.seekBar.max = (d / 1000).toInt() }
        vm.position.observe(viewLifecycleOwner) { p -> if (!seeking) { b.seekBar.progress = (p / 1000).toInt(); b.tvCurrentTime.text = fmt(p) } }
        vm.isPlaying.observe(viewLifecycleOwner) { p -> b.btnPlay.setImageResource(if (p) R.drawable.ic_pause else R.drawable.ic_play) }
        vm.maxVolume.observe(viewLifecycleOwner) { b.seekVolume.max = it }
        vm.volume.observe(viewLifecycleOwner) { b.seekVolume.progress = it }
        vm.isShuffle.observe(viewLifecycleOwner) { b.btnShuffle.alpha = if (it) 1f else 0.5f }
        vm.repeatMode.observe(viewLifecycleOwner) { b.btnRepeat.alpha = if (it != RepeatMode.OFF) 1f else 0.5f }
    }
    private fun fmt(ms: Long): String = String.format("%02d:%02d", (ms / 60000) % 60, (ms / 1000) % 60)
    override fun onDestroyView() { super.onDestroyView(); _b = null }
}
