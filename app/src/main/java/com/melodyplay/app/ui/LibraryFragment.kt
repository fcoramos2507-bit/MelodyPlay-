/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      LibraryFragment.kt
 *  AUTOR:        jfcore
 *  DESCRIPCION:  Biblioteca con buscador en tiempo real y boton de regreso
 *                al menu inicial (Home).
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.databinding.FragmentLibraryBinding
import com.melodyplay.app.viewmodel.MusicViewModel

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(HomeFragment())
        }

        val adapter = SongAdapter { song ->
            viewModel.playSong(song)
            (activity as MainActivity).replaceFragment(PlayerFragment())
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                viewModel.searchSongs(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        viewModel.filteredSongs.observe(viewLifecycleOwner) { songs ->
            adapter.submitList(songs)
            binding.emptyView.visibility = if (songs.isEmpty()) View.VISIBLE else View.GONE
            binding.tvCount.text = "${songs.size} canciones"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
