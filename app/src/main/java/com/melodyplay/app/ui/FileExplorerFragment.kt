/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      FileExplorerFragment.kt
 *  AUTOR:        jfcore
 *  DESCRIPCION:  Explorador de archivos para navegar carpetas y seleccionar
 *                canciones manualmente (dispositivo y Micro SD).
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.data.Song
import com.melodyplay.app.databinding.FragmentFileExplorerBinding
import com.melodyplay.app.viewmodel.MusicViewModel
import java.io.File

class FileExplorerFragment : Fragment() {

    private var _binding: FragmentFileExplorerBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MusicViewModel by activityViewModels()
    private lateinit var adapter: FileExplorerAdapter
    private var currentDir: File = Environment.getExternalStorageDirectory()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentFileExplorerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            (activity as MainActivity).replaceFragment(HomeFragment())
        }

        adapter = FileExplorerAdapter(
            onFolderClick = { folder ->
                currentDir = folder
                loadDirectory(folder)
            },
            onFileClick = { file ->
                playAudioFile(file)
            }
        )

        binding.recyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerView.adapter = adapter

        loadDirectory(currentDir)
    }

    private fun loadDirectory(dir: File) {
        binding.tvPath.text = dir.absolutePath
        val files = dir.listFiles()?.sortedWith(compareBy({ !it.isDirectory }, { it.name })) ?: emptyList()
        adapter.submitList(files)
    }

    private fun playAudioFile(file: File) {
        val uri = Uri.fromFile(file)
        val song = Song(
            id = file.hashCode().toLong(),
            title = file.nameWithoutExtension,
            artist = "Archivo local",
            album = file.parentFile?.name ?: "Desconocido",
            duration = 0,
            uri = uri,
            albumArtUri = null,
            path = file.absolutePath
        )
        viewModel.playSong(song)
        (activity as MainActivity).replaceFragment(PlayerFragment())
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
