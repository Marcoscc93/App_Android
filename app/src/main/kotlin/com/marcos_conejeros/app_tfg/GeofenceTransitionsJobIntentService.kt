package com.marcos_conejeros.app_tfg // Asegúrate de que este sea tu nombre de paquete real

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.JobIntentService
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.marcos_conejeros.app_tfg.data.LocationData
// No se necesitan Gson ni FirebaseOptions si se usa google-services.json
// import com.google.gson.Gson
// import com.google.firebase.FirebaseOptions

class GeofenceTransitionsJobIntentService : JobIntentService() {

    private lateinit var firebaseDb: FirebaseFirestore
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firebaseApp: FirebaseApp

    companion object {
        private const val TAG = "GeofenceTransitionsIS"
        private const val JOB_ID = 573
        private const val CHANNEL_ID = "TFG_APP_GEOFENCE_CHANNEL"
        private const val NOTIFICATION_ID = 123

        // GESTIÓN DE LAS VARIABLES INYECTADAS POR EL ENTORNO DE CANVAS
        // Declaramos las variables con valores por defecto para que el compilador de Android Studio no se queje.
        // Asumimos que el entorno de Canvas sobrescribirá estos valores en tiempo de ejecución.
        val appId: String = "default-app-id"
        val firebaseConfig: String = "{}" // String JSON por defecto
        val initialAuthToken: String? = null

        fun enqueueWork(context: Context, intent: Intent) {
            enqueueWork(context, GeofenceTransitionsJobIntentService::class.java, JOB_ID, intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        // INICIALIZACIÓN ESTÁNDAR DE FIREBASE
        // Si google-services.json está configurado correctamente, FirebaseApp.initializeApp(this)
        // inicializará la aplicación automáticamente.
        // FirebaseApp.getInstance() devuelve una instancia existente, o nulo si no existe.
        // Usamos `!!` para asegurar al compilador que la asignación será no nula.
        firebaseApp = if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        } else {
            FirebaseApp.getInstance()
        }!! // Aserción no nula para el resultado de todo el bloque if/else

        firebaseDb = Firebase.firestore
        firebaseAuth = Firebase.auth

        firebaseAuth.signInAnonymously()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    Log.d(TAG, "Auth anónima en servicio exitosa.")
                } else {
                    Log.e(TAG, "Auth anónima en servicio fallida.", task.exception)
                }
            }
    }

    override fun onHandleWork(intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent)
        if (geofencingEvent?.hasError() == true) {
            val errorMessage = "Error en GeofencingEvent: ${geofencingEvent.errorCode}"
            Log.e(TAG, errorMessage)
            return
        }

        val geofenceTransition = geofencingEvent?.geofenceTransition ?: return

        if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER ||
            geofenceTransition == Geofence.GEOFENCE_TRANSITION_EXIT) {

            val triggeringGeofences = geofencingEvent.triggeringGeofences

            val transitionType = when (geofenceTransition) {
                Geofence.GEOFENCE_TRANSITION_ENTER -> "entrada"
                Geofence.GEOFENCE_TRANSITION_EXIT -> "salida"
                else -> "desconocida"
            }

            triggeringGeofences?.forEach { geofence ->
                val geofenceId = geofence.requestId
                Log.i(TAG, "$transitionType en Geofence: $geofenceId")

                fetchLocationDetailsAndNotify(geofenceId, transitionType)
            }
        } else {
            Log.e(TAG, "Transición de Geofence desconocida: $geofenceTransition")
        }
    }

    private fun fetchLocationDetailsAndNotify(locationId: String, transitionType: String) {
        // La colección para datos públicos se define como /artifacts/{appId}/public/data/{your_collection_name}
        firebaseDb.collection("artifacts").document(appId) // Usa appId de Canvas
            .collection("public").document("data")
            .collection("locations").document(locationId)
            .get()
            .addOnSuccessListener { documentSnapshot ->
                if (documentSnapshot.exists()) {
                    val locationData = documentSnapshot.toObject(LocationData::class.java)
                    if (locationData != null) {
                        val title = "¡${transitionType.capitalize()} en ${locationData.name}!"
                        val message = locationData.description
                        sendNotification(title, message)
                    } else {
                        Log.w(TAG, "Documento de ubicación encontrado pero nulo: $locationId")
                        sendNotification("¡${transitionType.capitalize()} en un lugar!", "Toca para ver la información.")
                    }
                } else {
                    Log.w(TAG, "No se encontró la ubicación en Firestore para ID: $locationId")
                    sendNotification("¡${transitionType.capitalize()} en un lugar desconocido!", "Toca para ver la información.")
                }
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error al obtener detalles de ubicación desde Firestore para ID: $locationId", e)
                sendNotification("¡${transitionType.capitalize()} en un lugar!", "Error al cargar información.")
            }
    }

    @SuppressLint("MissingPermission")
    private fun sendNotification(title: String, message: String) {
        createNotificationChannel()

        val notificationIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(
                    this@GeofenceTransitionsJobIntentService,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                Log.w(TAG, "Permiso de notificaciones no concedido. No se puede mostrar la notificación.")
                return
            }
            notify(NOTIFICATION_ID, builder.build())
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) { // Usar Build.VERSION.SDK_INT para comparaciones
            val name = "Alertas de Ubicación TFG APP"
            val descriptionText = "Notificaciones para cuando llegas o sales de una ubicación definida."
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
