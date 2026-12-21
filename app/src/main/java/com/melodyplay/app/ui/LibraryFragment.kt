/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      LibraryFragment.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Fragment de la Biblioteca. Lista las canciones y filtra
 *                en tiempo real desde el campo de busqueda.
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
import com.melodyplay.app.databinding.FragmentLibraryBinding
import com.melodyplay.app.viewmodel.MusicViewModel

/** Muestra la biblioteca de canciones con buscador. */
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

        // Al tocar una cancion, se reproduce y se abre el reproductor
        val adapter = SongAdapter { song ->
            viewModel.playSong(song)
            (activity as MainActivity).replaceFragment(PlayerFragment())
        }

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        // Buscador con filtro en tiempo real
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.searchSongs(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Observa la lista filtrada y actualiza la UI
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
