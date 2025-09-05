package com.marcos_conejeros.app_tfg.data

import com.google.firebase.auth.FirebaseUser

/**
 * Esta clase almacena información de la sesión, como el rol del usuario,
 * para que pueda ser accedida desde cualquier parte de la aplicación sin
 * necesidad de pasarla entre actividades.
 */
object UserSession {
    // El rol del usuario, por defecto es GUEST (invitado).
    var userRole: UserRole = UserRole.GUEST
    // El objeto de usuario de Firebase, útil para obtener el UID.
    var currentUser: FirebaseUser? = null
}