package com.marcos_conejeros.app_tfg.data

import com.google.firebase.firestore.GeoPoint // ¡Importante: Asegúrate de que esta importación esté aquí!

/**
 * Clase de datos que representa una ubicación con sus detalles.
 *
 * @param id El ID único de la ubicación (será el RequestId de la Geofence y el ID del documento en Firestore).
 * @param name El nombre del lugar.
 * @param description Una descripción del lugar.
 * @param coordinates Las coordenadas de la ubicación como un objeto GeoPoint.
 * @param radius El radio de la geofence en metros.
 * @param imageUrl Una URL opcional para una imagen (para uso futuro).
 * @param order Un campo para ordenar las ubicaciones (para la lista y la ruta del mapa).
 */
data class LocationData(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val coordinates: GeoPoint = GeoPoint(0.0, 0.0), // <<-- ¡ASEGÚRATE DE QUE ESTO ESTÉ ASÍ!
    val radius: Float = 0.0f,
    val imageUrl: String? = null,
    val order: Int = 0
)
