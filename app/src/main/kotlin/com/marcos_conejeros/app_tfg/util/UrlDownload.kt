package com.marcos_conejeros.app_tfg.util

import android.util.Log
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.tasks.await

/**
 * Convierte un gs:// de Firebase Storage en una URL de descarga HTTPS.
 *
 * @param gsUrl enlace en formato gs://
 * @return String con la URL https o null si falla
 */
suspend fun getDownloadUrlSuspend(gsUrl: String): String? {
    return try {
        val storageRef = Firebase.storage.getReferenceFromUrl(gsUrl)
        val uri = storageRef.downloadUrl.await()
        uri.toString()
    } catch (e: Exception) {
        Log.e("FirebaseStorage", "Error obteniendo URL con coroutine: ${e.message}", e)
        null
    }
}
