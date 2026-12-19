/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MainActivity.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Actividad principal. Gestiona permisos, vincula el
 *                MusicService, carga las canciones, navega entre Fragments,
 *                actualiza la posicion cada 500ms y controla el MiniPlayer.
 * =========================================================================
 */
package com.melodyplay.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.melodyplay.app.databinding.ActivityMainBinding
import com.melodyplay.app.ui.LibraryFragment
import com.melodyplay.app.ui.PlayerFragment
import com.melodyplay.app.viewmodel.MusicViewModel

/** Pantalla principal de la app. Contiene el FrameLayout y el MiniPlayer. */
class MainActivity : AppCompatActivity() {

    // Acceso seguro a las vistas del layout (ViewBinding)
    private lateinit var binding: ActivityMainBinding
    // ViewModel compartido con todos los Fragments
    lateinit var viewModel: MusicViewModel
    // Timer para refrescar la posicion de reproduccion
    private val handler = Handler(Looper.getMainLooper())

    companion object {
        private const val PERMISSION_REQUEST = 1001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inicializar el ViewModel
        viewModel = ViewModelProvider(this)[MusicViewModel::class.java]

        // Al tocar el MiniPlayer, abrir el reproductor completo
        binding.miniPlayer.setOnClickListener {
            if (viewModel.currentSong.value != null) {
                replaceFragment(PlayerFragment())
            }
        }

        // Pedir permisos antes de cargar la musica
        if (checkPermissions()) initApp()
        else requestPermissions()
    }

    /** Verifica si ya se concedio el permiso de audio segun la version. */
    private fun checkPermissions(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO      // Android 13+
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE // Android 12-
        }
        return ContextCompat.checkSelfPermission(this, permission) ==
               PackageManager.PERMISSION_GRANTED
    }

    /** Solicita los permisos necesarios al usuario. */
    private fun requestPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST)
    }

    /** Callback cuando el usuario responde al cuadro de permisos. */
    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_REQUEST && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            initApp()
        }
    }

    /** Vincula el servicio, carga canciones y muestra la Biblioteca. */
    private fun initApp() {
        viewModel.bindService()
        viewModel.loadSongs()
        replaceFragment(LibraryFragment())
        startPositionUpdater()
        observeMiniPlayer()
    }

    /** Reemplaza el Fragment visible en el contenedor. */
    fun replaceFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    /** Muestra/oculta y refresca el MiniPlayer segun el estado. */
    private fun observeMiniPlayer() {
        viewModel.currentSong.observe(this) { song ->
            binding.miniPlayer.visibility =
                if (song != null) android.view.View.VISIBLE else android.view.View.GONE
            binding.miniPlayer.updateSong(song, viewModel.isPlaying.value == true)
        }
        viewModel.isPlaying.observe(this) { playing ->
            val song = viewModel.currentSong.value
            if (song != null) binding.miniPlayer.updateSong(song, playing)
        }
    }

    /** Loop que actualiza la posicion de reproduccion cada 500ms. */
    private fun startPositionUpdater() {
        handler.post(object : Runnable {
            override fun run() {
                viewModel.updatePosition()
                handler.postDelayed(this, 500)
            }
        })
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}
