package com.marcos_conejeros.app_tfg

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme
import com.marcos_conejeros.app_tfg.data.UserSession
import com.marcos_conejeros.app_tfg.data.UserRole
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App_TFGTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(
                        onNavigateToGallery = {
                            val intent = Intent(this, GalleryActivity::class.java)
                            startActivity(intent)
                        },
                        onNavigateToObservatory = {
                            val intent = Intent(this, ObservatoryActivity::class.java)
                            startActivity(intent)
                        },
                        onNavigateToSelectionRoute = {
                            val intent = Intent(this, RouteSelectionActivity::class.java)
                            startActivity(intent)
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(onNavigateToGallery: () -> Unit, onNavigateToObservatory: () -> Unit, onNavigateToSelectionRoute: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        MainContent(
            modifier = Modifier.padding(paddingValues),
            onNavigateToSelectionRoute = onNavigateToSelectionRoute,
            onNavigateToGallery = onNavigateToGallery,
            onNavigateToObservatory = onNavigateToObservatory
        )
    }
}

@Composable
fun MainContent(
    modifier: Modifier = Modifier,
    onNavigateToSelectionRoute: () -> Unit,
    onNavigateToGallery: () -> Unit,
    onNavigateToObservatory: () -> Unit
) {
    val userRole = UserSession.userRole // Obtiene el rol del usuario de la sesión
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "¡Bienvenido a la aplicación!",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 32.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNavigateToSelectionRoute,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text("Ver Rutas")
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onNavigateToObservatory,
            modifier = Modifier.fillMaxWidth(0.6f)
        ) {
            Text("Observatorio")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Botón de Galería con lógica condicional
        GalleryButton(userRole = userRole, onNavigateToGallery = onNavigateToGallery)
    }
}

@Composable
fun GalleryButton(userRole: UserRole, onNavigateToGallery: () -> Unit) {
    // Definimos el color y si el botón está habilitado
    val isEnabled = userRole == UserRole.NORMAL || userRole == UserRole.ADMIN
    val buttonColors = if (isEnabled) {
        ButtonDefaults.buttonColors() // Colores por defecto para el botón habilitado
    } else {
        ButtonDefaults.buttonColors(
            containerColor = Color.LightGray,
            contentColor = Color.DarkGray
        )
    }

    Button(
        onClick = { if (isEnabled) onNavigateToGallery() },
        modifier = Modifier.fillMaxWidth(0.6f),
        colors = buttonColors,
        enabled = isEnabled
    ) {
        // Añadimos el icono de candado si el usuario es invitado
        if (userRole == UserRole.GUEST) {
            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = "Acceso Restringido",
                modifier = Modifier.size(ButtonDefaults.IconSize)
            )
            Spacer(Modifier.size(ButtonDefaults.IconSpacing))
            Text("Galería")
        } else {
            Text("Galería")
        }
    }
}


@Preview(showBackground = true)
@Composable
fun MainPreview() {
    App_TFGTheme {
        MainScreen(onNavigateToGallery = {}, onNavigateToObservatory = {}, onNavigateToSelectionRoute = {})
    }
}
