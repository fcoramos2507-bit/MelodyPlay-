/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      Song.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Modelo de datos que representa una cancion. Guarda titulo,
 *                artista, album, duracion, URI de audio y portada.
 * =========================================================================
 */
package com.melodyplay.app.data

import android.net.Uri

/**
 * Data class que representa una cancion de la biblioteca.
 * @property id          ID unico en MediaStore
 * @property title       Titulo de la cancion
 * @property artist      Artista
 * @property album       Album
 * @property duration    Duracion en milisegundos
 * @property uri         URI para reproducir el audio
 * @property albumArtUri URI de la portada del album
 * @property path        Ruta absoluta del archivo (para leer el .lrc)
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val path: String
)
