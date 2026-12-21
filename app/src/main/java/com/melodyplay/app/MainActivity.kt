/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MainActivity.kt
 *  AUTOR:        jfcore
 *  VERSION:      2.0
 *  DESCRIPCION:  Actividad principal. Pide permisos de audio, inicia en el
 *                Home (bienvenida) y gestiona la navegacion + mini player.
 * =========================================================================
 */
package com.melodyplay.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.melodyplay.app.databinding.ActivityMainBinding
import com.melodyplay.app.ui.HomeFragment
import com.melodyplay.app.ui.PlayerFragment
import com.melodyplay.app.viewmodel.MusicViewModel

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val viewModel: MusicViewModel by viewModels()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ensureAudioPermission()
        setupMiniPlayer()

        if (savedInstanceState == null) {
            replaceFragment(HomeFragment())
        }
    }

    /** Pide permiso de lectura de audio (READ_MEDIA_AUDIO en Android 13+). */
    private fun ensureAudioPermission() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        if (ContextCompat.checkSelfPermission(this, permission)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(permission)
        }
    }

    private fun setupMiniPlayer() {
        binding.miniPlayer.setOnClickListener {
            replaceFragment(PlayerFragment())
        }
        viewModel.currentSong.observe(this) { song ->
            val isPlaying = viewModel.isPlaying.value ?: false
            binding.miniPlayer.updateSong(song, isPlaying)
            binding.miniPlayer.visibility =
                if (song != null) View.VISIBLE else View.GONE
        }
        viewModel.isPlaying.observe(this) { playing ->
            viewModel.currentSong.value?.let { binding.miniPlayer.updateSong(it, playing) }
        }
    }

    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    override fun onBackPressed() {
        if (supportFragmentManager.backStackEntryCount > 0) {
            supportFragmentManager.popBackStack()
        } else {
            super.onBackPressed()
        }
    }
}
