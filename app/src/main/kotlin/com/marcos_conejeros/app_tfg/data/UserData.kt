package com.marcos_conejeros.app_tfg.data

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties

// Clase para almacenar los datos del usuario en Firestore
@IgnoreExtraProperties
data class UserData(
    val uid: String? = null,
    val role: String = UserRole.GUEST.name.lowercase()
)

// Enum para representar los roles de usuario de forma segura
enum class UserRole {
    GUEST,
    NORMAL,
    ADMIN;

    companion object {
        fun fromString(role: String): UserRole {
            return try {
                UserRole.valueOf(role.uppercase())
            } catch (e: IllegalArgumentException) {
                GUEST // Valor predeterminado en caso de que el rol no sea reconocido
            }
        }
    }
}