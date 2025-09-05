package com.marcos_conejeros.app_tfg.util

import android.content.Context
import android.util.Log
import android.widget.Toast
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase

/**
 * Inicializa Firebase (App, Firestore y Auth).
 * Esta función se puede usar en cualquier Activity o ViewModel.
 *
 * @param context Context necesario para inicializar FirebaseApp si no está inicializado.
 * @return Triple con (FirebaseApp, FirebaseFirestore, FirebaseAuth)
 */
fun initializeFirebase(context: Context): Triple<FirebaseApp, FirebaseFirestore, FirebaseAuth>? {
    return try {
        val firebaseAppInstance: FirebaseApp = if (FirebaseApp.getApps(context).isEmpty()) {
            Log.d("FirebaseUtils", "Firebase no inicializado, llamando a FirebaseApp.initializeApp")
            FirebaseApp.initializeApp(context) ?: throw IllegalStateException("No se pudo inicializar FirebaseApp")
        } else {
            Log.d("FirebaseUtils", "Firebase ya inicializado, usando instancia existente")
            FirebaseApp.getInstance()
        }

        val db = Firebase.firestore
        val auth = Firebase.auth

        Triple(firebaseAppInstance, db, auth)
    } catch (e: Exception) {
        Log.e("FirebaseUtils", "Error al inicializar Firebase: ${e.message}", e)
        Toast.makeText(context, "Error al inicializar Firebase: ${e.message}", Toast.LENGTH_LONG).show()
        null
    }
}
