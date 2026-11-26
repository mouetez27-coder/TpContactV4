package com.example.tpcontacts.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream

/**
 * Copie les photos dans filesDir : une URI de galerie est temporaire et peut
 * devenir illisible après redémarrage, contrairement à un fichier interne.
 * La valeur enregistrée en base est le chemin absolu de ce fichier.
 */
object PhotoStore {

    private const val DIR = "photos"

    fun saveFromGallery(context: Context, uri: Uri): String? {
        return try {
            val file = newFile(context)
            val input = context.contentResolver.openInputStream(uri) ?: return null
            input.use { source ->
                FileOutputStream(file).use { output -> source.copyTo(output) }
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveBitmap(context: Context, bitmap: Bitmap): String? = try {
        val file = newFile(context)
        FileOutputStream(file).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)
        }
        file.absolutePath
    } catch (_: Exception) {
        null
    }

    fun load(path: String?): Bitmap? {
        if (path.isNullOrBlank()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val sample = maxOf(1, bounds.outWidth / 512, bounds.outHeight / 512)
            BitmapFactory.decodeFile(
                path,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun newFile(context: Context): File {
        val directory = File(context.filesDir, DIR).apply { mkdirs() }
        return File.createTempFile("contact_", ".jpg", directory)
    }
}
