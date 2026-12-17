plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "it.anas.fotopulizia"
    compileSdk = 35

    defaultConfig {
        applicationId = "it.anas.fotopulizia"
        minSdk = 33
        targetSdk = 35
        versionCode = 1
        versionName = "1.0-prova"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
}

dependencies {
    // Nessuna dipendenza di runtime oltre alla libreria standard di Kotlin (aggiunta dal plugin).
    testImplementation("junit:junit:4.13.2")
}
