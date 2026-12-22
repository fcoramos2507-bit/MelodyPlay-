/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      EqualizerFragment.kt
 *  AUTOR:        jfcore
 *  VERSION:      2.0
 *  DESCRIPCION:  Fragment del ecualizador de 5 bandas. Usa la API real de
 *                android.media.audiofx.Equalizer con sus metodos correctos:
 *                numberOfBands, getBandLevelRange, getCenterFreq,
 *                getBandLevel y setBandLevel.
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.media.audiofx.Equalizer
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.data.EqualizerPresets
import com.melodyplay.app.databinding.FragmentEqualizerBinding
import com.melodyplay.app.viewmodel.MusicViewModel

class EqualizerFragment : Fragment() {

    private var _binding: FragmentEqualizerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()
    private var equalizer: Equalizer? = null

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEqualizerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(HomeFragment())
        }

        // Inicializar el ecualizador de Android (sessionId 0 = sesion global)
        equalizer = Equalizer(0, 0)
        equalizer?.enabled = true

        setupPresets()
        setupBands()
    }

    /** Crea los chips de presets (Personalizado, Rock, Pop, Jazz, etc.). */
    private fun setupPresets() {
        binding.presetsContainer.removeAllViews()
        EqualizerPresets.PRESETS.forEach { (name, gains) ->
            val chip = TextView(requireContext()).apply {
                text = name
                setPadding(24, 12, 24, 12)
                setBackgroundResource(R.drawable.preset_bg)
                setTextColor(0xFF121212.toInt())
                textSize = 14f
            }
            chip.setOnClickListener {
                applyPreset(gains)
            }
            binding.presetsContainer.addView(chip)
        }
    }

    /** Crea los sliders de cada banda del ecualizador. */
    private fun setupBands() {
        val eq = equalizer ?: return
        binding.eqContainer.removeAllViews()

        val numBands = eq.numberOfBands
        val range = eq.bandLevelRange  // ShortArray [min, max]
        val minLevel = range[0].toInt()
        val maxLevel = range[1].toInt()

        for (band in 0 until numBands) {
            val freqHz = eq.getCenterFreq(band.toShort()) / 1000
            val currentLevel = eq.getBandLevel(band.toShort()).toInt()

            val row = LayoutInflater.from(requireContext())
                .inflate(R.layout.item_eq_band, binding.eqContainer, false)

            val tvFreq = row.findViewById<TextView>(R.id.tvFreq)
            val seekBand = row.findViewById<SeekBar>(R.id.seekBand)

            tvFreq.text = formatFreq(freqHz)
            seekBand.max = maxLevel - minLevel
            seekBand.progress = currentLevel - minLevel

            seekBand.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        eq.setBandLevel(band.toShort(), (progress + minLevel).toShort())
                    }
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })

            binding.eqContainer.addView(row)
        }
    }

    /** Aplica un preset (array de ganancias en dB) a todas las bandas. */
    private fun applyPreset(gains: ShortArray) {
        val eq = equalizer ?: return
        val numBands = eq.numberOfBands.coerceAtMost(gains.size)
        for (band in 0 until numBands) {
            eq.setBandLevel(band.toShort(), gains[band])
        }
        // Refrescar los sliders
        setupBands()
    }

    /** Formatea la frecuencia: 1000 -> "1 kHz", 14000 -> "14 kHz". */
    private fun formatFreq(hz: Int): String = when {
        hz >= 1000 -> "${hz / 1000} kHz"
        else -> "$hz Hz"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        equalizer?.release()
        _binding = null
    }
}
