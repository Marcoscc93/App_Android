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
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.ktx.storage

/**
 * Singleton para inicializar y acceder a Firebase desde cualquier parte de la app.
 */
object FirebaseUtils {

    private var _firebaseApp: FirebaseApp? = null
    private var _firestore: FirebaseFirestore? = null
    private var _auth: FirebaseAuth? = null
    private var _storage: FirebaseStorage? = null

    val firebaseApp: FirebaseApp
        get() = _firebaseApp ?: throw IllegalStateException("Firebase no ha sido inicializado. Llama a initialize(context) primero.")

    val firestore: FirebaseFirestore
        get() = _firestore ?: throw IllegalStateException("Firestore no ha sido inicializado. Llama a initialize(context) primero.")

    val auth: FirebaseAuth
        get() = _auth ?: throw IllegalStateException("Auth no ha sido inicializado. Llama a initialize(context) primero.")

    val storage: FirebaseStorage
        get() = _storage ?: throw IllegalStateException("Storage no ha sido inicializado. Llama a initialize(context) primero.")

    /**
     * Inicializa Firebase si aún no lo está.
     * Esta función debe llamarse al inicio de la app (por ejemplo en Application o en la primera Activity).
     */
    fun initialize(context: Context) {
        try {
            if (_firebaseApp == null) {
                _firebaseApp = if (FirebaseApp.getApps(context).isEmpty()) {
                    Log.d("FirebaseUtils", "Inicializando FirebaseApp por primera vez...")
                    FirebaseApp.initializeApp(context)
                        ?: throw IllegalStateException("No se pudo inicializar FirebaseApp")
                } else {
                    Log.d("FirebaseUtils", "FirebaseApp ya estaba inicializado, usando instancia existente")
                    FirebaseApp.getInstance()
                }

                _firestore = Firebase.firestore
                _auth = Firebase.auth
                _storage = Firebase.storage

                Log.d("FirebaseUtils", "Firebase inicializado correctamente ✅")
            } else {
                Log.d("FirebaseUtils", "FirebaseUtils ya estaba inicializado, reutilizando instancias")
            }
        } catch (e: Exception) {
            Log.e("FirebaseUtils", "Error al inicializar Firebase: ${e.message}", e)
            Toast.makeText(context, "Error al inicializar Firebase: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}
