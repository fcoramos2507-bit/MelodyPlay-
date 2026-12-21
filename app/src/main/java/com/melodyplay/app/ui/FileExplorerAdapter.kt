/*
 * =========================================================================
 *  PROYECTO:     MelodyPlay - Reproductor de Musica Android
 *  ARCHIVO:      FileExplorerAdapter.kt
 *  AUTOR:        jfcore
 *  DESCRIPCION:  Adapter para mostrar carpetas y archivos de audio en el
 *                explorador de archivos.
 * =========================================================================
 */
package com.melodyplay.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.melodyplay.app.databinding.ItemFileExplorerBinding
import java.io.File

class FileExplorerAdapter(
    private val onFolderClick: (File) -> Unit,
    private val onFileClick: (File) -> Unit
) : ListAdapter<File, FileExplorerAdapter.ViewHolder>(DiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemFileExplorerBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemFileExplorerBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(file: File) {
            binding.tvName.text = file.name
            binding.tvName.setTextColor(
                if (file.isDirectory) 0xFFBB86FC.toInt() else 0xFFE6E1E5.toInt()
            )
            binding.root.setOnClickListener {
                if (file.isDirectory) {
                    onFolderClick(file)
                } else {
                    onFileClick(file)
                }
            }
        }
    }

    object DiffCallback : DiffUtil.ItemCallback<File>() {
        override fun areItemsTheSame(oldItem: File, newItem: File) =
            oldItem.absolutePath == newItem.absolutePath
        override fun areContentsTheSame(oldItem: File, newItem: File) =
            oldItem == newItem
    }
}
