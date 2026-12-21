/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MainActivity.kt
 *  AUTOR:        jfcore
 *  VERSION:      2.0
 *  DESCRIPCION:  Actividad principal. Punto de entrada de la app.
 *                Inicia en el Home (pantalla de bienvenida), gestiona la
 *                navegacion entre fragments y muestra el mini player
 *                persistente en la parte inferior.
 * =========================================================================
 */
package com.melodyplay.app

import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.melodyplay.app.databinding.ActivityMainBinding
import com.melodyplay.app.ui.HomeFragment
import com.melodyplay.app.ui.PlayerFragment
import com.melodyplay.app.viewmodel.MusicViewModel

/**
 * Actividad unica que hospeda todos los fragments y el mini player.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupMiniPlayer()

        // Al iniciar, mostrar la pantalla de bienvenida (Home)
        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }
    }

    /** Configura el mini player: clic para abrir el reproductor completo. */
    private fun setupMiniPlayer() {
        binding.miniPlayer.setOnClickListener {
            replaceFragment(PlayerFragment())
        }

        // Observa la cancion actual y el estado para refrescar el mini player
        viewModel.currentSong.observe(this) { song ->
            val isPlaying = viewModel.isPlaying.value ?: false
            binding.miniPlayer.updateSong(song, isPlaying)
            binding.miniPlayer.visibility =
                if (song != null) android.view.View.VISIBLE else android.view.View.GONE
        }

        viewModel.isPlaying.observe(this) { playing ->
            val song = viewModel.currentSong.value
            if (song != null) {
                binding.miniPlayer.updateSong(song, playing)
            }
        }
    }

    /**
     * Reemplaza el fragment actual en el contenedor principal.
     * Usado por HomeFragment, AboutFragment, PlayerFragment, etc.
     */
    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    override fun onBackPressed() {
        // Si hay fragments en el back stack, regresa; si no, cierra normal
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            super.onBackPressed()
        }
    }
}
