/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      LrcParser.kt
 *  AUTOR:        Jose Francisco Ramos Espinosa
 *  VERSION:      2.0
 *  DESCRIPCION:  Lector de archivos .lrc (letras sincronizadas). Extrae
 *                cada linea con su marca de tiempo [mm:ss.xx].
 * =========================================================================
 */
package com.melodyplay.app.data

import java.io.File

/** Linea de letra con su tiempo en milisegundos. */
data class LrcLine(val timeMs: Long, val text: String)

/** Objeto que parsea archivos .lrc estandar. */
object LrcParser {

    /** Busca el .lrc homonimo de la cancion y devuelve sus lineas ordenadas. */
    fun parse(songPath: String): List<LrcLine> {
        val lrcPath = songPath.substringBeforeLast('.') + ".lrc"
        val file = File(lrcPath)
        if (!file.exists()) return emptyList()

        val lines = mutableListOf<LrcLine>()
        val regex = Regex("\\[(\\d{2}):(\\d{2})\\.(\\d{2,3})](.*)")

        file.bufferedReader().useLines { fileLines ->
            for (line in fileLines) {
                val match = regex.find(line) ?: continue
                val min = match.groupValues[1].toLong()
                val sec = match.groupValues[2].toLong()
                val ms = match.groupValues[3].let {
                    if (it.length == 2) it.toLong() * 10 else it.toLong()
                }
                val timeMs = min * 60000 + sec * 1000 + ms
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) lines.add(LrcLine(timeMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }

    /** Devuelve el indice de la linea activa segun la posicion actual. */
    fun getCurrentLine(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        for (i in lines.indices.reversed()) {
            if (positionMs >= lines[i].timeMs) return i
        }
        return 0
    }
}
