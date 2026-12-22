/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      HomeFragment.kt
 *  AUTOR:        jfcore
 *  VERSION:      2.0
 *  DESCRIPCION:  Pantalla de inicio con botones para abrir el explorador
 *                de archivos (dispositivo o SD) y la seccion "Acerca de".
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.melodyplay.app.MainActivity
import com.melodyplay.app.R
import com.melodyplay.app.databinding.FragmentHomeBinding
import java.io.File

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Boton dispositivo: abre el almacenamiento interno
        binding.btnScanDevice.setOnClickListener {
            val rootDir = Environment.getExternalStorageDirectory()
            val fragment = FileExplorerFragment.newInstance(rootDir, "Dispositivo")
            (activity as MainActivity).replaceFragment(fragment)
        }

        // Boton SD: verifica si hay tarjeta SD instalada
        binding.btnScanSD.setOnClickListener {
            val sdCard = getSdCardPath()
            if (sdCard != null) {
                val fragment = FileExplorerFragment.newInstance(sdCard, "Tarjeta SD")
                (activity as MainActivity).replaceFragment(fragment)
            } else {
                Toast.makeText(requireContext(), "No hay tarjeta SD instalada", Toast.LENGTH_LONG).show()
            }
        }

        // Boton acerca de
        binding.btnAbout.setOnClickListener {
            (activity as MainActivity).replaceFragment(AboutFragment())
        }
    }

    /** Busca la ruta de la tarjeta SD externa. */
    private fun getSdCardPath(): File? {
        val externalDirs = requireContext().getExternalFilesDirs(null)
        // El primer elemento es el almacenamiento interno, el segundo (si existe) es la SD
        return if (externalDirs.size > 1 && externalDirs[1] != null) {
            // Subir desde Android/data/com.melodyplay.app/files hasta la raiz de la SD
            var sdRoot = externalDirs[1]
            while (sdRoot?.parentFile != null) {
                sdRoot = sdRoot.parentFile
            }
            sdRoot
        } else {
            null
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
