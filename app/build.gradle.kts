plugins {

    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)

    // El plugin de Google Services también va aquí
    id("com.google.gms.google-services")

}

android {
    namespace = "com.marcos_conejeros.app_tfg"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.marcos_conejeros.app_tfg"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)

    // Dependencia principal de Google Sign-in
    implementation("com.google.android.gms:play-services-auth:21.0.0")

    // Corrutinas para simplificar las llamadas a los servicios de Google Play
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.1")

    // *** NUEVA DEPENDENCIA PARA SERVICIOS DE UBICACIÓN Y GEOFENCING ***
    implementation ("com.google.android.gms:play-services-location:21.0.1")

    // BOM de Firebase para gestionar las versiones de las librerías
    implementation(platform("com.google.firebase:firebase-bom:33.15.0"))

    // TODO: Add the dependencies for Firebase products you want to use
    // When using the BoM, don't specify versions in Firebase dependencies
    implementation("com.google.firebase:firebase-analytics")

    // Dependencia de Firestore
    implementation("com.google.firebase:firebase-firestore-ktx")
    // Dependencia de Firebase Authentication
    implementation("com.google.firebase:firebase-auth-ktx")

    // Dependencia para Firebase Storage
    implementation("com.google.firebase:firebase-storage-ktx")

    // Dependencia para Firebase Realtime Database
    // La usamos para poder cargar las imagenes de manera asíncrona
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Google Maps Compose (Asegúrate de que esta versión sea 4.3.0 o superior)
    implementation("com.google.maps.android:maps-compose:4.3.0")
    implementation("com.google.android.gms:play-services-maps:18.2.0")

    // Añadimos la dependencia GSON
    implementation ("com.google.code.gson:gson:2.10.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
