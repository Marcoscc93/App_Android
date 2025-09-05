package com.marcos_conejeros.app_tfg

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.tasks.await
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme
import android.util.Log
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.aspectRatio
import com.google.firebase.auth.FirebaseAuth

class GalleryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App_TFGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    GalleryScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen() {
    // Scaffold proporciona una estructura básica para la pantalla
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Galería de Fotos") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        // Contenido de la galería
        GalleryContent(
            modifier = Modifier.padding(paddingValues)
        )
    }
}

@Composable
fun GalleryContent(modifier: Modifier = Modifier) {
    var images by remember { mutableStateOf<List<String>>(emptyList()) }
    val storage = Firebase.storage
    val storageRef = storage.reference
    val auth = FirebaseAuth.getInstance()
    var isUserAuthenticated by remember { mutableStateOf(false) }

    // Listener para el estado de autenticación del usuario
    DisposableEffect(auth) {
        val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            // Actualizar el estado de autenticación
            isUserAuthenticated = firebaseAuth.currentUser != null
            if (isUserAuthenticated) {
                // Loguea el UID para depuración
                Log.d("GalleryContent", "User is authenticated: UID = ${firebaseAuth.currentUser?.uid}")
            } else {
                Log.d("GalleryContent", "User is not authenticated.")
            }
        }

        auth.addAuthStateListener(authStateListener)
        onDispose {
            auth.removeAuthStateListener(authStateListener)
        }
    }

    // Efecto para cargar las imágenes solo si el usuario está autenticado
    LaunchedEffect(isUserAuthenticated) {
        if (isUserAuthenticated) {
            try {
                val projectPhotosRef = storageRef.child("proyecto")
                val uploadedPhotosRef = storageRef.child("subidas")

                Log.d("FirebaseStorage", "Listing files from 'proyecto'...")
                val projectPhotoList = projectPhotosRef.listAll().await()
                val projectUrls = projectPhotoList.items.mapNotNull { it.downloadUrl.await()?.toString() }
                Log.d("FirebaseStorage", "Found ${projectUrls.size} files in 'proyecto'")

                Log.d("FirebaseStorage", "Listing files from 'subidas'...")
                val uploadedPhotoList = uploadedPhotosRef.listAll().await()
                val uploadedUrls = uploadedPhotoList.items.mapNotNull { it.downloadUrl.await()?.toString() }
                Log.d("FirebaseStorage", "Found ${uploadedUrls.size} files in 'subidas'")

                images = projectUrls + uploadedUrls
                Log.d("GalleryContent", "Images loaded: ${images.size}")
            } catch (e: Exception) {
                Log.e("GalleryContent", "Error loading images: ${e.message}", e)
            }
        }
    }

    // Muestra el progreso de carga o un mensaje de error si no hay imágenes o si el usuario no está autenticado
    if (!isUserAuthenticated) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Por favor, inicie sesión para ver la galería.")
        }
    } else if (images.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }
    } else {
        // Muestra la galería de imágenes
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = modifier
                .fillMaxSize()
                .padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(images) { imageUrl ->
                Image(
                    painter = rememberAsyncImagePainter(model = imageUrl),
                    contentDescription = null, // Descripción de la imagen
                    modifier = Modifier
                        .aspectRatio(1f)
                        .fillMaxWidth()
                )
            }
        }
    }
}

// Función de vista previa
@Preview(showBackground = true)
@Composable
fun GalleryPreview() {
    App_TFGTheme {
        GalleryScreen()
    }
}
