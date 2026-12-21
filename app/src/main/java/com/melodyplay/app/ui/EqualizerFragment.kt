/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      EqualizerFragment.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Fragment del ecualizador. Genera un slider por cada banda
 *                de frecuencia y botones para aplicar presets.
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.SeekBar
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.data.EqualizerPresets
import com.melodyplay.app.databinding.FragmentEqualizerBinding
import com.melodyplay.app.viewmodel.MusicViewModel

/** Ecualizador de 5 bandas con presets. */
class EqualizerFragment : Fragment() {

    private var _binding: FragmentEqualizerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()

    // Referencia a los sliders para poder actualizarlos al aplicar un preset
    private val bandSeekBars = mutableListOf<SeekBar>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentEqualizerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Volver al reproductor
        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(PlayerFragment())
        }

        // Datos del ecualizador del dispositivo
        val numBands = viewModel.getEqualizerBands()
        val range = viewModel.getBandLevelRange()

        // Crear un slider por cada banda de frecuencia
        if (numBands > 0 && range != null) {
            val min = range[0].toInt()
            val max = range[1].toInt()

            for (i in 0 until numBands) {
                val bandView = layoutInflater.inflate(R.layout.item_eq_band, binding.eqContainer, false)
                val tvFreq = bandView.findViewById<TextView>(R.id.tvFreq)
                val seekBar = bandView.findViewById<SeekBar>(R.id.seekBand)

                // Frecuencia central de la banda
                val freq = viewModel.getBandCenterFreq(i.toShort())
                tvFreq.text = formatFreq(freq)

                // Configurar rango y valor actual del slider
                seekBar.max = max - min
                seekBar.progress = viewModel.getBandLevel(i.toShort()).toInt() - min

                // Al mover el slider, aplicar la ganancia a la banda
                seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                        if (fromUser) viewModel.setEqualizerBand(i.toShort(), (progress + min).toShort())
                    }
                    override fun onStartTrackingTouch(sb: SeekBar?) {}
                    override fun onStopTrackingTouch(sb: SeekBar?) {}
                })

                bandSeekBars.add(seekBar)
                binding.eqContainer.addView(bandView)
            }
        }

        // Crear un boton por cada preset
        for ((name, levels) in EqualizerPresets.PRESETS) {
            val tv = TextView(requireContext()).apply {
                text = name
                setPadding(24, 16, 24, 16)
                setBackgroundResource(R.drawable.preset_bg)
                setTextColor(resources.getColor(R.color.on_surface, null))
            }
            // Al tocar el preset, aplicar sus valores a todas las bandas
            tv.setOnClickListener {
                if (numBands > 0 && range != null) {
                    val min = range[0].toInt()
                    for (i in 0 until minOf(levels.size, numBands.toInt())) {
                        val level = levels[i].toInt()
                        viewModel.setEqualizerBand(i.toShort(), level.toShort())
                        if (i < bandSeekBars.size) {
                            bandSeekBars[i].progress = level - min
                        }
                    }
                }
            }
            binding.presetsContainer.addView(tv)
        }
    }

    /** Formatea la frecuencia en Hz o kHz. */
    private fun formatFreq(hz: Int): String {
        return if (hz >= 1000) "${hz / 1000} kHz" else "$hz Hz"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
