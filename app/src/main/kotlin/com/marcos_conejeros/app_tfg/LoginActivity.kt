package com.marcos_conejeros.app_tfg

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.marcos_conejeros.app_tfg.ui.theme.App_TFGTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.marcos_conejeros.app_tfg.data.UserData
import com.marcos_conejeros.app_tfg.data.UserRole
import com.marcos_conejeros.app_tfg.data.UserSession

/**
 * Actividad principal de inicio de sesión de la aplicación.
 *
 * Se encarga de la interfaz de usuario para el login, registro y acceso como invitado.
 * Utiliza Firebase Authentication para gestionar la autenticación de usuarios.
 * Después de una autenticación exitosa, recupera el rol del usuario de Firestore
 * y almacena la información de la sesión en el objeto Singleton `UserSession`.
 */
class LoginActivity : ComponentActivity() {

    // Instancias de Firebase para autenticación y base de datos Firestore.
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private val appId: String = System.getProperty("__app_id") ?: "default-app-id"

    // Cliente de Google Sign-in para la autenticación con Google.
    private lateinit var googleSignInClient: GoogleSignInClient

    // Estados para gestionar los mensajes de la interfaz de usuario.
    private var activityMessage by mutableStateOf("")
    private var activityShowMessageDialog by mutableStateOf(false)

    // Launcher para el flujo de inicio de sesión de Google.
    private val googleSignInLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)!!
            Log.d("LoginActivity", "Google sign-in successful.")
            CoroutineScope(Dispatchers.IO).launch {
                // Autenticación con Firebase usando las credenciales de Google.
                val credential = GoogleAuthProvider.getCredential(account.idToken, null)
                val authResult = auth.signInWithCredential(credential).await()
                saveSessionAndNavigate(authResult.user?.uid, authResult.user, isNewUser = true)
            }
        } catch (e: Exception) {
            Log.w("LoginActivity", "Google sign-in failed", e)
            activityMessage = "Error en el inicio de sesión con Google: ${e.message}"
            activityShowMessageDialog = true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializa FirebaseApp, Auth y Firestore.
        FirebaseApp.initializeApp(this)
        auth = Firebase.auth
        db = Firebase.firestore

        // Configura el cliente de Google Sign-in para solicitar el ID y el ID Token.
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        setContent {
            App_TFGTheme {
                // Estados para el mensaje de la UI, sincronizados con los estados de la Activity.
                var message by remember { mutableStateOf(activityMessage) }
                var showMessageDialog by remember { mutableStateOf(activityShowMessageDialog) }
                var showRegisterDialog by remember { mutableStateOf(false) }

                // Sincroniza los estados de la Activity con los estados de la UI.
                LaunchedEffect(activityMessage) { message = activityMessage }
                LaunchedEffect(activityShowMessageDialog) { showMessageDialog = activityShowMessageDialog }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LoginScreenContent(
                        onLogin = { email, password -> signIn(email, password) },
                        onRegister = { showRegisterDialog = true },
                        onGuestLogin = { signInAnonymously() },
                        onGoogleSignIn = { handleGoogleSignIn() }
                    )

                    // Muestra un diálogo de alerta si `showMessageDialog` es true.
                    if (showMessageDialog) {
                        AlertDialog(
                            onDismissRequest = { activityShowMessageDialog = false },
                            title = { Text("Información") },
                            text = { Text(message) },
                            confirmButton = {
                                Button(onClick = { activityShowMessageDialog = false }) {
                                    Text("OK")
                                }
                            }
                        )
                    }

                    // Muestra el diálogo de registro si `showRegisterDialog` es true.
                    if (showRegisterDialog) {
                        RegistrationDialog(
                            onConfirmRegister = { email, password ->
                                register(email, password)
                                showRegisterDialog = false
                            },
                            onDismiss = { showRegisterDialog = false }
                        )
                    }
                }
            }
        }
    }

    private fun signIn(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) { // Comprueba si los campos están vacíos.
            activityMessage = "Por favor, introduce email y contraseña."
            activityShowMessageDialog = true
            return
        }
        CoroutineScope(Dispatchers.IO).launch { // Inicia una corrutina.
            try {
                // Inicia sesión y espera el resultado de forma no bloqueante.
                val authResult = auth.signInWithEmailAndPassword(email, password).await()
                Log.d("LoginActivity", "signInWithEmail:success")
                // Si la autenticación es exitosa, guarda la sesión y navega.
                saveSessionAndNavigate(authResult.user?.uid, authResult.user)
            } catch (e: Exception) {
                Log.w("LoginActivity", "signInWithEmail:failure", e)
                activityMessage = "Error de inicio de sesión: ${e.message}"
                activityShowMessageDialog = true
            }
        }
    }

    private fun register(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) { // Comprueba si los campos están vacíos.
            activityMessage = "Por favor, introduce email y contraseña."
            activityShowMessageDialog = true
            return
        }
        CoroutineScope(Dispatchers.IO).launch { // Inicia una corrutina.
            try {
                // Crea el usuario y espera el resultado.
                val authResult = auth.createUserWithEmailAndPassword(email, password).await()
                Log.d("LoginActivity", "createUserWithEmail:success")
                // Si el registro es exitoso, guarda la sesión y navega.
                saveSessionAndNavigate(authResult.user?.uid, authResult.user, isNewUser = true)
            } catch (e: Exception) {
                Log.w("LoginActivity", "createUserWithEmail:failure", e)
                activityMessage = "Error de registro: ${e.message}"
                activityShowMessageDialog = true
            }
        }
    }

    private fun signInAnonymously() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // Inicia sesión de forma anónima.
                val authResult = auth.signInAnonymously().await()
                Log.d("LoginActivity", "signInAnonymously:success")
                // Si la autenticación es exitosa, guarda la sesión y navega.
                saveSessionAndNavigate(authResult.user?.uid, authResult.user)
            } catch (e: Exception) {
                Log.w("LoginActivity", "signInAnonymously:failure", e)
                activityMessage = "Error al iniciar sesión como invitado: ${e.message}"
                activityShowMessageDialog = true
            }
        }
    }

    /**
     * Inicia el flujo de autenticación con Google.
     * Lanza un Intent para que el usuario seleccione su cuenta de Google.
     */
    private fun handleGoogleSignIn() {
        val signInIntent = googleSignInClient.signInIntent
        googleSignInLauncher.launch(signInIntent)
    }

    /**
     * Función suspendida que recupera los datos del usuario de Firestore,
     * los guarda en el Singleton y navega a la siguiente Activity.
     *
     * @param uid El ID del usuario autenticado.
     * @param firebaseUser El objeto FirebaseUser autenticado.
     * @param isNewUser Indica si el usuario es nuevo, lo que determina su rol inicial.
     */
    private suspend fun saveSessionAndNavigate(uid: String?, firebaseUser: com.google.firebase.auth.FirebaseUser?, isNewUser: Boolean = false) {
        if (uid == null || firebaseUser == null) {
            activityMessage = "Error: Usuario no encontrado."
            activityShowMessageDialog = true
            return
        }

        val userDocRef = db.collection("artifacts")
            .document(appId)
            .collection("public")
            .document("data")
            .collection("users")
            .document(uid)

        try {
            val userDoc = userDocRef.get().await()

            // Lógica para determinar el rol del usuario.
            val userRole = if (userDoc.exists()) {
                // Si el documento ya existe, usamos el rol que ya está en Firestore.
                val user = userDoc.toObject(UserData::class.java)
                UserRole.fromString(user?.role ?: UserRole.GUEST.name)
            } else {
                // Si el documento NO existe, es un usuario nuevo.
                // Asignamos el rol basado en si es un registro nuevo o un invitado.
                if (isNewUser) {
                    val newUser = UserData(role = UserRole.NORMAL.name.lowercase())
                    userDocRef.set(newUser).await()
                    UserRole.NORMAL
                } else {
                    val newUser = UserData(role = UserRole.GUEST.name.lowercase())
                    userDocRef.set(newUser).await()
                    UserRole.GUEST
                }
            }

            // Almacenamos el rol y el usuario en nuestro Singleton `UserSession`.
            UserSession.userRole = userRole
            UserSession.currentUser = firebaseUser

            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
            finish()
        } catch (e: Exception) {
            activityMessage = "Error al guardar los datos del usuario: ${e.message}"
            activityShowMessageDialog = true
            Log.e("LoginActivity", "Error saving user session: ${e.message}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationDialog(onConfirmRegister: (String, String) -> Unit, onDismiss: () -> Unit) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Registrarse") },
        text = {
            Column {
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Correo electrónico") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Contraseña") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirmRegister(email, password) }) {
                Text("Confirmar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreenContent(
    onLogin: (String, String) -> Unit,
    onRegister: () -> Unit,
    onGuestLogin: () -> Unit,
    onGoogleSignIn: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Contraseña") },
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = { onLogin(email, password) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Conectar")
        }
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            onClick = onRegister,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Registrarse")
        }
        Spacer(modifier = Modifier.height(16.dp))
        TextButton(
            onClick = onGuestLogin,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Continuar como Invitado")
        }
        Spacer(modifier = Modifier.height(16.dp))
        // Botón para la autenticación con Google
        Button(
            onClick = onGoogleSignIn,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Iniciar sesión con Google")
        }
    }
}
