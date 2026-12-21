/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      PlayerFragment.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Fragment del reproductor completo. Muestra portada,
 *                metadatos, letra sincronizada, barra de progreso,
 *                controles (shuffle/prev/play/next/repeat), volumen y
 *                colores dinamicos extraidos de la portada (Palette).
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
import androidx.palette.graphics.Palette
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.data.LrcParser
import com.melodyplay.app.databinding.FragmentPlayerBinding
import com.melodyplay.app.service.RepeatMode
import com.melodyplay.app.viewmodel.MusicViewModel

/** Reproductor de musica a pantalla completa. */
class PlayerFragment : Fragment() {

    private var _binding: FragmentPlayerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()

    // Evita que la barra salte mientras el usuario la arrastra
    private var userIsSeeking = false

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPlayerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ==================== LISTENERS DE BOTONES ====================
        binding.btnPlay.setOnClickListener { viewModel.togglePlayPause() }
        binding.btnNext.setOnClickListener { viewModel.next() }
        binding.btnPrevious.setOnClickListener { viewModel.previous() }
        binding.btnShuffle.setOnClickListener { viewModel.toggleShuffle() }
        binding.btnRepeat.setOnClickListener { viewModel.cycleRepeatMode() }
        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(LibraryFragment())
        }
        binding.btnEqualizer.setOnClickListener {
            (activity as MainActivity).replaceFragment(EqualizerFragment())
        }

        // ==================== BARRA DE PROGRESO ====================
        binding.seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) binding.tvCurrentTime.text = formatTime(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) { userIsSeeking = true }
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.let { viewModel.seek(it.progress) }
                userIsSeeking = false
            }
        })

        // ==================== CONTROL DE VOLUMEN ====================
        binding.seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) viewModel.setVolume(progress)
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // ==================== OBSERVADORES (LiveData) ====================

        // Cancion actual: titulo, artista, album y portada
        viewModel.currentSong.observe(viewLifecycleOwner) { song ->
            song ?: return@observe
            binding.tvTitle.text = song.title
            binding.tvArtist.text = song.artist
            binding.tvAlbum.text = song.album
            val opts = RequestOptions().transform(RoundedCorners(24))
            Glide.with(this).load(song.albumArtUri).apply(opts)
                .placeholder(R.drawable.ic_music_note)
                .into(binding.ivAlbumArt)
        }

        // Estado play/pause: cambia el icono del boton
        viewModel.isPlaying.observe(viewLifecycleOwner) { playing ->
            binding.btnPlay.setImageResource(if (playing) R.drawable.ic_pause else R.drawable.ic_play)
        }

        // Posicion actual: mueve la barra y refresca la letra
        viewModel.position.observe(viewLifecycleOwner) { pos ->
            if (!userIsSeeking) {
                binding.seekBar.progress = pos
                binding.tvCurrentTime.text = formatTime(pos)
            }
            updateLyrics(pos)
        }

        // Duracion total: define el maximo de la barra
        viewModel.duration.observe(viewLifecycleOwner) { dur ->
            binding.seekBar.max = dur
            binding.tvTotalTime.text = formatTime(dur)
        }

        // Modo aleatorio: atenua el boton si esta apagado
        viewModel.shuffleEnabled.observe(viewLifecycleOwner) { enabled ->
            binding.btnShuffle.alpha = if (enabled) 1f else 0.5f
        }

        // Modo repeticion: cambia icono y opacidad
        viewModel.repeatMode.observe(viewLifecycleOwner) { mode ->
            when (mode) {
                RepeatMode.OFF -> {
                    binding.btnRepeat.setImageResource(R.drawable.ic_repeat)
                    binding.btnRepeat.alpha = 0.5f
                }
                RepeatMode.ALL -> {
                    binding.btnRepeat.setImageResource(R.drawable.ic_repeat)
                    binding.btnRepeat.alpha = 1f
                }
                RepeatMode.ONE -> {
                    binding.btnRepeat.setImageResource(R.drawable.ic_repeat_one)
                    binding.btnRepeat.alpha = 1f
                }
            }
        }

        // Portada -> extrae color dominante con Palette y pinta el fondo
        viewModel.albumArtBitmap.observe(viewLifecycleOwner) { bmp ->
            if (bmp != null) {
                Palette.from(bmp).generate { palette ->
                    val vibrant = palette?.getVibrantColor(0xFF6750A4.toInt()) ?: 0xFF6750A4.toInt()
                    binding.root.setBackgroundColor(vibrant)
                    binding.tvTitle.setTextColor(
                        palette?.getLightVibrantColor(0xFFFFFFFF.toInt()) ?: 0xFFFFFFFF.toInt()
                    )
                    binding.tvArtist.setTextColor(
                        palette?.getLightVibrantColor(0xDDFFFFFF.toInt()) ?: 0xDDFFFFFF.toInt()
                    )
                }
            } else {
                binding.root.setBackgroundColor(resources.getColor(R.color.surface_default, null))
            }
        }

        // Volumen del sistema
        viewModel.volume.observe(viewLifecycleOwner) { vol ->
            binding.seekVolume.max = viewModel.maxVolume.value ?: 15
            binding.seekVolume.progress = vol
        }

        // Letra sincronizada
        viewModel.lyrics.observe(viewLifecycleOwner) {
            updateLyrics(viewModel.position.value ?: 0)
        }
    }

    /** Muestra la linea de letra correspondiente a la posicion actual. */
    private fun updateLyrics(positionMs: Int) {
        val lines = viewModel.lyrics.value ?: return
        val index = LrcParser.getCurrentLine(lines, positionMs.toLong())
        binding.tvLyrics.text = if (index >= 0) lines[index].text else "♪ Sin letra disponible ♪"
    }

    /** Convierte milisegundos a formato mm:ss. */
    private fun formatTime(ms: Int): String {
        val totalSec = ms / 1000
        return String.format("%02d:%02d", totalSec / 60, totalSec % 60)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
