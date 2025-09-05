package com.marcos_conejeros.app_tfg

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme

class ObservatoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App_TFGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ObservatoryScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ObservatoryScreen() {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Observatorio") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        ObservatoryContent(modifier = Modifier.padding(paddingValues))
    }
}

@Composable
fun ObservatoryContent(modifier: Modifier = Modifier) {
    val scrollState = rememberScrollState()

    // Firestore para leer datos (imagen + descripción)
    val db = Firebase.firestore
    // Storage para convertir gs:// a downloadUrl
    val storage = Firebase.storage

    // Estados que almacenan la info a mostrar
    var imageUrl by remember { mutableStateOf<String?>(null) }
    var description by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    // Efecto que carga los datos al iniciar la pantalla
    LaunchedEffect(Unit) {
        val docRef = db.collection("artifacts")
            .document("default-app-id")
            .collection("public")
            .document("data")
            .collection("information")
            .document("observatory")

        docRef.get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    // Leemos los campos de Firestore
                    val rawUrl = document.getString("imageUrl")
                    description = document.getString("description")

                    if (rawUrl != null) {
                        if (rawUrl.startsWith("gs://")) {
                            // 🔹 Si es una referencia gs://, pedimos el downloadUrl
                            val storageRef = storage.getReferenceFromUrl(rawUrl)
                            storageRef.downloadUrl
                                .addOnSuccessListener { uri ->
                                    imageUrl = uri.toString()
                                    Log.d("ObservatoryContent", "Download URL obtenida: $imageUrl")
                                    isLoading = false
                                }
                                .addOnFailureListener { e ->
                                    Log.e("ObservatoryContent", "Error obteniendo downloadUrl", e)
                                    isLoading = false
                                }
                        } else {
                            // 🔹 Si ya es un enlace https válido lo usamos directamente
                            imageUrl = rawUrl
                            isLoading = false
                        }
                    } else {
                        isLoading = false
                    }
                } else {
                    Log.d("ObservatoryContent", "El documento no existe")
                    isLoading = false
                }
            }
            .addOnFailureListener { exception ->
                Log.w("ObservatoryContent", "Error al obtener el documento: ", exception)
                isLoading = false
            }
    }

    // Mientras cargamos datos mostramos un spinner
    if (isLoading) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        // Una vez cargados los datos mostramos contenido
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Imagen del observatorio
            imageUrl?.let {
                Image(
                    painter = rememberAsyncImagePainter(model = it),
                    contentDescription = "Imagen del observatorio",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentScale = ContentScale.Crop
                )
            }

            // Título
            Text(
                text = "Sobre el Observatorio",
                style = MaterialTheme.typography.headlineMedium
            )

            // Descripción
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ObservatoryScreenPreview() {
    App_TFGTheme {
        ObservatoryScreen()
    }
}
