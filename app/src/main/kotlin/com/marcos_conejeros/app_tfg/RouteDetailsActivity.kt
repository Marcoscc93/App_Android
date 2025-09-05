package com.marcos_conejeros.app_tfg

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.maps.android.compose.*
import com.marcos_conejeros.app_tfg.data.LocationData
import com.marcos_conejeros.app_tfg.data.RouteData
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme
import kotlinx.coroutines.tasks.await

class RouteDetailsActivity : ComponentActivity() {

    private var routeData by mutableStateOf<RouteData?>(null)
    private var locations by mutableStateOf<List<LocationData>>(emptyList())
    private var showMapScreen by mutableStateOf(false)

    companion object {
        private const val TAG = "RouteDetailsActivity"
        val appId: String = "default-app-id"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val routeId = intent.getStringExtra("routeId")
        if (routeId == null) {
            Toast.makeText(this, "No se recibió ninguna ruta", Toast.LENGTH_LONG).show()
            finish()
            return
        }

        initializeFirebase()
        fetchRouteDetails(routeId)
        fetchRouteLocations(routeId)

        setContent {
            App_TFGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.White
                ) {
                    if (showMapScreen) {
                        MapScreenContent(
                            locations = locations,
                            onBack = { showMapScreen = false }
                        )
                    } else {
                        RouteDetailsScreen(
                            routeData = routeData,
                            locations = locations,
                            onBack = { finish() },
                            onOpenMap = { showMapScreen = true }
                        )
                    }
                }
            }
        }
    }

    /** Inicialización de Firebase */
    private fun initializeFirebase() {
        try {
            val firebaseAppInstance: FirebaseApp? = if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            } else {
                FirebaseApp.getInstance()
            }

            if (firebaseAppInstance != null) {
                db = Firebase.firestore
                auth = Firebase.auth
            } else {
                Toast.makeText(this, "Error inicializando Firebase", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fatal al inicializar Firebase: ${e.message}", e)
        }
    }

    /** Cargar datos de la ruta desde Firestore */
    private fun fetchRouteDetails(routeId: String) {
        db.collection("artifacts").document(appId)
            .collection("public").document("data")
            .collection("routes").document(routeId)
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w(TAG, "Error obteniendo ruta: ${e.message}", e)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val route = snapshot.toObject(RouteData::class.java)
                    routeData = route?.copy(id = snapshot.id)
                }
            }
    }

    /** Cargar ubicaciones de la ruta y convertir gs:// a https:// */
    private fun fetchRouteLocations(routeId: String) {
        db.collection("artifacts").document(appId)
            .collection("public").document("data")
            .collection("routes").document(routeId)
            .collection("locations")
            .orderBy("order")
            .addSnapshotListener { snapshot, e ->
                if (e != null) {
                    Log.w(TAG, "Error obteniendo ubicaciones: ${e.message}", e)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val fetchedLocations = mutableListOf<LocationData>()
                    for (doc in snapshot.documents) {
                        val loc = doc.toObject(LocationData::class.java)
                        if (loc != null) {
                            // Convertir gs:// a https:// en background
                            val finalUrl = runBlockingConvert(loc.imageUrl)
                            fetchedLocations.add(loc.copy(id = doc.id, imageUrl = finalUrl))
                        }
                    }
                    locations = fetchedLocations
                }
            }
    }

    /** Helper: convierte gs:// en https suspendiendo, pero adaptado a snapshotListener */
    private fun runBlockingConvert(gsUrl: String?): String? {
        if (gsUrl == null) return null
        return if (gsUrl.startsWith("gs://")) {
            try {
                val storageRef = Firebase.storage.getReferenceFromUrl(gsUrl)
                val uri = storageRef.downloadUrl.await()
                uri.toString()
            } catch (e: Exception) {
                Log.e(TAG, "Error convirtiendo URL $gsUrl", e)
                null
            }
        } else gsUrl
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailsScreen(
    routeData: RouteData?,
    locations: List<LocationData>,
    onBack: () -> Unit,
    onOpenMap: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalles de la Ruta") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onOpenMap) {
                Text("Mapa")
            }
        }
    ) { paddingValues ->
        if (routeData == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Imagen de la ruta (ya convertida en fetchRouteDetails si gs://)
                routeData.imageUrl?.let { url ->
                    AsyncImage(
                        model = url,
                        contentDescription = "Imagen de la ruta",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentScale = ContentScale.Crop
                    )
                }

                // Nombre y descripción
                Text(
                    text = routeData.name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = routeData.description,
                    style = MaterialTheme.typography.bodyLarge
                )

                // Lista de ubicaciones
                if (locations.isEmpty()) {
                    Text(
                        "No hay ubicaciones definidas para esta ruta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray
                    )
                } else {
                    locations.forEach { loc ->
                        LocationCard(location = loc)
                    }
                }
            }
        }
    }
}

@Composable
fun LocationCard(location: LocationData) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable { expanded = !expanded }
            .animateContentSize(animationSpec = tween(durationMillis = 300)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.height(if (expanded) 220.dp else 120.dp)) {
            // Fondo con imagen si existe
            location.imageUrl?.let { url ->
                AsyncImage(
                    model = url,
                    contentDescription = "Imagen de ${location.name}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                // Degradado para legibilidad
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)),
                                startY = 100f
                            )
                        )
                )
            }

            // Texto encima
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Text(
                    text = location.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (expanded) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = location.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Lat: ${location.coordinates.latitude}, Lon: ${location.coordinates.longitude}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )
                    Text(
                        text = "Radio: ${location.radius}m, Orden: ${location.order}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.LightGray
                    )
                }
            }
        }
    }
}

@Composable
fun MapScreenContent(
    locations: List<LocationData>,
    onBack: () -> Unit
) {
    // Cámara inicial = ubicación con menor "order"
    val initialLatLng = locations.minByOrNull { it.order }?.let { loc ->
        LatLng(loc.coordinates.latitude, loc.coordinates.longitude)
    } ?: LatLng(38.3452, -0.4907) // Alicante por defecto

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialLatLng, 14f)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        IconButton(onClick = onBack) {
            Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
        }
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = true) // puntito azul oficial
        ) {
            // Marcadores para ubicaciones
            locations.forEach { location ->
                Marker(
                    state = MarkerState(position = LatLng(location.coordinates.latitude, location.coordinates.longitude)),
                    title = location.name,
                    snippet = location.description
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RouteDetailsPreview() {
    App_TFGTheme {
        RouteDetailsScreen(
            routeData = RouteData(
                id = "123",
                name = "Ruta de ejemplo",
                description = "Descripción de ejemplo.",
                imageUrl = null
            ),
            locations = listOf(
                LocationData(
                    id = "1",
                    name = "Punto A",
                    description = "Ubicación de prueba",
                    coordinates = GeoPoint(38.3, -0.49),
                    radius = 50f,
                    order = 0,
                    imageUrl = null
                )
            ),
            onBack = {},
            onOpenMap = {}
        )
    }
}
