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
import com.melodyplay.app.viewmodel.MusicViewModel

class PlayerFragment : Fragment() {

    private var _binding: FragmentPlayerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()
    private var isUserSeeking = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlayerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Flecha atras -> Home
        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(HomeFragment())
        }

        // Ecualizador
        binding.btnEqualizer.setOnClickListener {
            (activity as MainActivity).replaceFragment(EqualizerFragment())
        }

        // Play/Pause
        binding.btnPlay.setOnClickListener {
            viewModel.togglePlayPause()
        }

        // Anterior
        binding.btnPrevious.setOnClickListener {
            viewModel.playPrevious()
        }

        // Siguiente
        binding.btnNext.setOnClickListener {
            viewModel.playNext()
        }

        // Shuffle
        binding.btnShuffle.setOnClickListener {
            viewModel.toggleShuffle()
        }

        // Repeat
        binding.btnRepeat.setOnClickListener {
            viewModel.toggleRepeat()
        }

        // Barra de progreso
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {}
            override fun onStartTrackingTouch(seekBar: SeekBar?) { isUserSeeking = true }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isUserSeeking = false
                seekBar?.progress?.let { viewModel.seekTo(it.toLong() * 1000) }
            }
        })

        // Volumen
        binding.seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setVolume(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Observar cancion actual
        viewModel.currentSong.observe(viewLifecycleOwner) { song ->
            song ?: return@observe
            binding.tvTitle.text = song.title
            binding.tvArtist.text = song.artist
            binding.tvAlbum.text = song.album

            Glide.with(this)
                .load(song.albumArtUri)
                .placeholder(R.drawable.ic_music_note)
                .into(binding.ivAlbumArt)

            // Duracion total
            if (song.duration > 0) {
                binding.tvTotalTime.text = formatTime(song.duration)
                binding.seekBar.max = (song.duration / 1000).toInt()
            }
        }

        // Observar posicion (actualiza barra y tiempo)
        viewModel.position.observe(viewLifecycleOwner) { positionMs ->
            if (!isUserSeeking) {
                binding.seekBar.progress = (positionMs / 1000).toInt()
                binding.tvCurrentTime.text = formatTime(positionMs)
            }
        }

        // Observar estado play/pause
        viewModel.isPlaying.observe(viewLifecycleOwner) { isPlaying ->
            binding.btnPlay.setImageResource(
                if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
            )
        }

        // Observar volumen maximo
        viewModel.maxVolume.observe(viewLifecycleOwner) { maxVol ->
            binding.seekVolume.max = maxVol
        }

        // Observar volumen actual
        viewModel.volume.observe(viewLifecycleOwner) { vol ->
            binding.seekVolume.progress = vol
        }

        // Observar shuffle/repeat
        viewModel.isShuffle.observe(viewLifecycleOwner) { shuffle ->
            binding.btnShuffle.alpha = if (shuffle) 1f else 0.5f
        }
        viewModel.repeatMode.observe(viewLifecycleOwner) { mode ->
            binding.btnRepeat.alpha = if (mode != null && mode != RepeatMode.OFF) 1f else 0.5f
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d", minutes, seconds)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
