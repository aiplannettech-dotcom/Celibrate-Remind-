package com.example.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object PhotoStorageHelper {

  suspend fun copyUriToInternalStorage(context: Context, sourceUri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val photosDir = File(context.filesDir, "reminder_photos").apply { mkdirs() }
        val targetFile = File(photosDir, "photo_${UUID.randomUUID()}.jpg")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          FileOutputStream(targetFile).use { output ->
            input.copyTo(output)
          }
        } ?: return@withContext null
        targetFile.absolutePath
      }.getOrNull()
    }

  fun deletePhotoIfExists(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching {
      val file = File(path)
      if (file.exists()) file.delete()
    }
  }
}
