/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      MusicRepository.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Consulta el MediaStore y obtiene todas las canciones
 *                del dispositivo, manejando diferencias entre versiones.
 * =========================================================================
 */
package com.melodyplay.app.data

   import android.content.ContentUris
   import android.content.Context
   import android.net.Uri
   import android.os.Build
   import android.provider.MediaStore

   class MusicRepository(private val context: Context) {
       fun getAllSongs(): List<Song> {
           val songs = mutableListOf<Song>()
           val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
               MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
           } else {
               MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
           }

           val projection = arrayOf(
               MediaStore.Audio.Media._ID,
               MediaStore.Audio.Media.TITLE,
               MediaStore.Audio.Media.ARTIST,
               MediaStore.Audio.Media.ALBUM,
               MediaStore.Audio.Media.ALBUM_ID,
               MediaStore.Audio.Media.DURATION,
               MediaStore.Audio.Media.DATA
           )

           val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 5000"
           val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

           context.contentResolver.query(collection, projection, selection, null, sortOrder)?.use { cursor ->
               val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
               val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
               val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
               val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
               val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
               val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
               val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

               while (cursor.moveToNext()) {
                   val id = cursor.getLong(idColumn)
                   val title = cursor.getString(titleColumn) ?: "Desconocido"
                   val artist = cursor.getString(artistColumn) ?: "Artista desconocido"
                   val album = cursor.getString(albumColumn) ?: "Album desconocido"
                   val albumId = cursor.getLong(albumIdColumn)
                   val duration = cursor.getLong(durationColumn)
                   val path = cursor.getString(dataColumn) ?: ""

                   val contentUri = ContentUris.withAppendedId(collection, id)
                   val albumArtUri = ContentUris.withAppendedId(
                       Uri.parse("content://media/external/audio/albumart"), albumId
                   )
                   songs.add(Song(id, title, artist, album, duration, contentUri, albumArtUri, path))
               }
           }
           return songs
       }
   }
}
