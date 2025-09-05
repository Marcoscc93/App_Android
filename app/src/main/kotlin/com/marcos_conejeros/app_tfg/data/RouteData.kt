package com.marcos_conejeros.app_tfg.data

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.DocumentId

// Clase de datos para representar una Ruta
data class RouteData(
    @DocumentId @Exclude // Para que Firebase lo mapee automáticamente al ID del documento
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val imageUrl: String? = null // Opcional: URL de imagen para la ruta
)