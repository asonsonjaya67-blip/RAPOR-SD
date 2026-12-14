package com.example.util

import android.content.Context
import android.net.Uri
import java.io.File

object MediaHelper {
    fun persistPickedImage(context: Context, sourceUri: Uri, prefix: String): String? {
        return try {
            val dir = File(context.filesDir, "media").apply { mkdirs() }
            val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(destFile).toString()
        } catch (_: Exception) {
            sourceUri.toString()
        }
    }
}
