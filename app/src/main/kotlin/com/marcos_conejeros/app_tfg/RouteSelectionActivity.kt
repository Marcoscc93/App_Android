/**
 * =========================================================================================
 * Archivo: RouteSelectionActivity.kt
 * ----------------------------------------------------------------------------------------
 * Propósito:
 * Esta Activity se encarga de mostrar al usuario una lista de rutas disponibles.
 * Permite a los usuarios seleccionar una ruta para ver sus detalles (funcionalidad futura).
 * Los usuarios con rol de 'ADMIN' tienen la capacidad de añadir nuevas rutas a través
 * de un botón flotante que abre un diálogo de creación.
 *
 * Componentes Clave:
 * - Conexión con Firebase Firestore para leer y escribir datos en tiempo real.
 * - Interfaz de usuario construida íntegramente con Jetpack Compose.
 * - Muestra una lista de rutas usando LazyColumn para un rendimiento óptimo.
 * - Utiliza un Scaffold como estructura principal de la pantalla (barra superior, contenido, FAB).
 * - Muestra un FloatingActionButton (FAB) condicionalmente, solo visible para administradores.
 * - Gestiona estados internos (como la visibilidad de diálogos) usando `remember` y `mutableStateOf`.
 * =========================================================================================
 */
package com.marcos_conejeros.app_tfg

// Importaciones necesarias de Android, Jetpack Compose y Firebase
import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase
import com.marcos_conejeros.app_tfg.data.RouteData
import com.marcos_conejeros.app_tfg.data.UserRole
import com.marcos_conejeros.app_tfg.data.UserSession
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
class RouteSelectionActivity : ComponentActivity() {

    // --- PROPIEDADES DE LA ACTIVITY ---

    // Instancia para gestionar la autenticación de Firebase.
    private lateinit var auth: FirebaseAuth
    // Instancia para interactuar con la base de datos de Firestore.
    private lateinit var db: FirebaseFirestore
    // ID de la aplicación, utilizado para estructurar los datos en Firestore.
    private val appId: String = System.getProperty("__app_id") ?: "default-app-id"

    // Estados para gestionar los mensajes que se muestran en un diálogo de alerta.
    // Se usan a nivel de Activity para poder ser modificados desde callbacks de Firebase.
    private var activityMessage by mutableStateOf("")
    private var activityShowMessageDialog by mutableStateOf(false)

    /**
     * Método principal que se llama al crear la Activity.
     * Aquí se inicializa Firebase y se define la interfaz de usuario con setContent.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Inicializa los servicios de Firebase en el contexto de esta Activity.
        FirebaseApp.initializeApp(this)
        auth = Firebase.auth
        db = FirebaseFirestore.getInstance()

        // Establece el contenido de la UI usando Jetpack Compose.
        setContent {
            App_TFGTheme {
                // --- GESTIÓN DE ESTADOS DE LA UI ---

                // Estados locales de la UI que se sincronizan con los de la Activity.
                var message by remember { mutableStateOf(activityMessage) }
                var showMessageDialog by remember { mutableStateOf(activityShowMessageDialog) }
                // Estado para controlar si el diálogo de "Añadir Ruta" está visible o no.
                var showAddRouteDialog by remember { mutableStateOf(false) }

                // Efectos que observan cambios en los estados de la Activity y actualizan los locales.
                LaunchedEffect(activityMessage) { message = activityMessage }
                LaunchedEffect(activityShowMessageDialog) { showMessageDialog = activityShowMessageDialog }

                // Contenedor principal de la aplicación.
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Estado que almacena la lista de rutas. `mutableStateListOf` es ideal para
                    // listas que cambian, ya que Compose reaccionará a sus modificaciones.
                    val routes = remember { mutableStateListOf<RouteData>() }

                    // --- LÓGICA DE CARGA DE DATOS ---

                    // Efecto que se ejecuta una sola vez cuando el Composable entra en la composición.
                    // Perfecto para cargar datos iniciales.
                    LaunchedEffect(Unit) {
                        try {
                            // Se establece una escucha en tiempo real en la colección de rutas.
                            // Esto significa que cualquier cambio en Firestore (añadir, borrar, etc.)
                            // se reflejará automáticamente en la app.
                            db.collection("artifacts").document(appId)
                                .collection("public").document("data")
                                .collection("routes")
                                .addSnapshotListener { snapshots, e ->
                                    // Manejo de errores de conexión con Firestore.
                                    if (e != null) {
                                        Log.w("RouteSelectionActivity", "Listen failed.", e)
                                        activityMessage = "Error al cargar rutas: ${e.message}"
                                        activityShowMessageDialog = true
                                        return@addSnapshotListener
                                    }

                                    // Si la conexión es exitosa y hay datos...
                                    if (snapshots != null) {
                                        // Limpiamos la lista actual para evitar duplicados.
                                        routes.clear()
                                        // Recorremos cada documento recibido de Firestore.
                                        for (document in snapshots.documents) {
                                            // Convertimos el documento a nuestro objeto de datos `RouteData`.
                                            val route = document.toObject(RouteData::class.java)
                                            if (route != null) {
                                                // Añadimos la ruta a nuestra lista de estado.
                                                // El `copy` se usa para asegurar que el ID del documento se asigne correctamente.
                                                routes.add(route.copy(id = document.id))
                                            }
                                        }
                                        Log.d("RouteSelectionActivity", "Rutas actualizadas: ${routes.size}")
                                    }
                                }
                        } catch (e: Exception) {
                            // Captura de cualquier otra excepción durante la inicialización.
                            activityMessage = "Error en la inicialización: ${e.message}"
                            activityShowMessageDialog = true
                            Log.e("RouteSelectionActivity", "Error in LaunchedEffect: ${e.message}")
                        }
                    }

                    // --- DIÁLOGOS DE LA UI ---

                    // Diálogo de alerta para mostrar mensajes de información o error.
                    if (showMessageDialog) {
                        AlertDialog(
                            onDismissRequest = { activityShowMessageDialog = false },
                            title = { Text("Información") },
                            text = { Text(message) },
                            confirmButton = {
                                Button(onClick = { activityShowMessageDialog = false }) { Text("OK") }
                            }
                        )
                    }

                    // Diálogo personalizado para añadir una nueva ruta.
                    if (showAddRouteDialog) {
                        AddRouteDialog(
                            onDismissRequest = { showAddRouteDialog = false },
                            onAddRoute = { name, description, imageUrl ->
                                // Cuando el usuario confirma, llamamos a la función que guarda en Firestore.
                                addRouteToFirestore(name, description, imageUrl,
                                    onMessage = { msg -> activityMessage = msg },
                                    onShowDialog = { show -> activityShowMessageDialog = show }
                                )
                                showAddRouteDialog = false // Cierra el diálogo tras confirmar.
                            }
                        )
                    }

                    // --- ESTRUCTURA PRINCIPAL DE LA PANTALLA ---

                    // Scaffold proporciona la estructura básica de Material Design (barra superior, FAB, etc.).
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text("Seleccionar Ruta") },
                                navigationIcon = {
                                    // Botón para volver a la pantalla anterior.
                                    IconButton(onClick = { finish() }) {
                                        Icon(Icons.Filled.ArrowBack, contentDescription = "Volver")
                                    }
                                },
                                // Colores personalizados para la barra superior.
                                colors = TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        },
                        floatingActionButton = {
                            // Lógica para mostrar el botón flotante condicionalmente.
                            // 1. Obtenemos el rol del usuario que ha iniciado sesión desde el Singleton.
                            val userRole = UserSession.userRole

                            // 2. Mostramos el botón SOLAMENTE si el usuario es un administrador.
                            if (userRole == UserRole.ADMIN) {
                                FloatingActionButton(
                                    onClick = { showAddRouteDialog = true }, // Al hacer clic, muestra el diálogo.
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ) {
                                    Icon(Icons.Filled.Add, "Añadir Ruta")
                                }
                            }
                        }
                    ) { paddingValues ->
                        // Contenido principal de la pantalla, se le pasa el padding de la TopAppBar.
                        RouteSelectionScreenContent(
                            modifier = Modifier.padding(paddingValues),
                            routes = routes,
                            onRouteSelected = { routeId ->
                                // Lógica a ejecutar cuando se selecciona una ruta (actualmente muestra un log y un mensaje).
                                Log.d("RouteSelectionActivity", "Ruta seleccionada: $routeId.")
                                val intent = Intent(this, RouteDetailsActivity::class.java).apply {
                                    putExtra("ROUTE_ID", routeId)//Pasamos el ID de la ruta seleccionada.
                                }
                                startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }

    /**
     * Función privada que crea un objeto RouteData y lo guarda en Firestore.
     * @param name Nombre de la nueva ruta.
     * @param description Descripción de la nueva ruta.
     * @param imageUrl URL opcional de una imagen para la ruta.
     * @param onMessage Callback para enviar mensajes de vuelta a la UI.
     * @param onShowDialog Callback para controlar la visibilidad del diálogo de mensajes.
     */
    private fun addRouteToFirestore(name: String, description: String, imageUrl: String?, onMessage: (String) -> Unit, onShowDialog: (Boolean) -> Unit) {
        val newRoute = RouteData(
            id = UUID.randomUUID().toString(), // Genera un ID único para la ruta.
            name = name,
            description = description,
            imageUrl = imageUrl
        )
        // Apunta a la colección y establece el nuevo documento con el ID generado.
        db.collection("artifacts").document(appId)
            .collection("public").document("data")
            .collection("routes").document(newRoute.id)
            .set(newRoute)
            .addOnSuccessListener {
                // Si la operación tiene éxito, informa al usuario.
                Log.d("RouteSelectionActivity", "Ruta añadida con éxito: ${newRoute.name}")
                onMessage("Ruta '${newRoute.name}' añadida con éxito.")
                onShowDialog(true)
            }
            .addOnFailureListener { e ->
                // Si la operación falla, informa del error.
                Log.e("RouteSelectionActivity", "Error añadiendo ruta", e)
                onMessage("Error al añadir ruta: ${e.message}")
                onShowDialog(true)
            }
    }
}

/**
 * Composable que define el diálogo para añadir una nueva ruta.
 * Es un formulario con campos para el nombre, descripción y URL de la imagen.
 * @param onDismissRequest Se ejecuta cuando el usuario cierra el diálogo.
 * @param onAddRoute Se ejecuta cuando el usuario pulsa "Guardar", pasando los datos introducidos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddRouteDialog(
    onDismissRequest: () -> Unit,
    onAddRoute: (name: String, description: String, imageUrl: String?) -> Unit
) {
    // Estados para almacenar el contenido de los campos de texto del diálogo.
    var routeName by remember { mutableStateOf("") }
    var routeDescription by remember { mutableStateOf("") }
    var routeImageUrl by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text("Añadir Nueva Ruta") },
        text = {
            // Columna para organizar los campos de texto verticalmente.
            Column(
                modifier = Modifier.padding(top = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = routeName,
                    onValueChange = { routeName = it },
                    label = { Text("Nombre de la Ruta") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = routeDescription,
                    onValueChange = { routeDescription = it },
                    label = { Text("Descripción") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = routeImageUrl,
                    onValueChange = { routeImageUrl = it },
                    label = { Text("URL de Imagen (opcional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Solo se permite guardar si el nombre de la ruta no está vacío.
                    if (routeName.isNotBlank()) {
                        // Llama al callback con los datos, eliminando espacios en blanco sobrantes.
                        // La URL de la imagen solo se pasa si no está en blanco.
                        onAddRoute(routeName.trim(), routeDescription.trim(), routeImageUrl.trim().takeIf { it.isNotBlank() })
                    }
                }
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            Button(onClick = onDismissRequest) {
                Text("Cancelar")
            }
        }
    )
}

/**
 * Composable que define el contenido principal de la pantalla.
 * Muestra un mensaje si la lista de rutas está vacía, o la lista de rutas en caso contrario.
 * @param modifier Modificador para aplicar padding y otros estilos.
 * @param routes La lista de rutas a mostrar.
 * @param onRouteSelected Callback que se ejecuta cuando se hace clic en una ruta.
 */
@Composable
fun RouteSelectionScreenContent(modifier: Modifier = Modifier, routes: List<RouteData>, onRouteSelected: (String) -> Unit) {
    Column(modifier = modifier.fillMaxSize()) {
        if (routes.isEmpty()) {
            // Mensaje que se muestra cuando no hay rutas que mostrar.
            Text(
                text = "No hay rutas disponibles. Pulsa '+' para añadir una.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        } else {
            // LazyColumn es la forma recomendada de mostrar listas largas.
            // Solo compone y renderiza los elementos que son visibles en pantalla.
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Itera sobre la lista de rutas y crea un Composable `RouteCard` para cada una.
                items(routes) { route ->
                    RouteCard(route = route, onClick = { onRouteSelected(route.id) })
                }
            }
        }
    }
}

/**
 * Composable que define la apariencia de una única tarjeta de ruta en la lista.
 * @param route El objeto de datos de la ruta a mostrar.
 * @param onClick El callback a ejecutar cuando se pulsa sobre la tarjeta.
 */
@Composable
fun RouteCard(route: RouteData, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick), // Hace que toda la tarjeta sea clicable.
        shape = RoundedCornerShape(12.dp), // Bordes redondeados.
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Sombra.
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Muestra el nombre de la ruta.
            Text(
                text = route.name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            // Muestra la descripción de la ruta.
            Text(
                text = route.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}