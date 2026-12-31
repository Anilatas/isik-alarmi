plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.isikalarm"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.isikalarm"
        minSdk = 27 // setShowWhenLocked / setTurnScreenOn bu sürümden itibaren var
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

// Bilerek hiç bağımlılık yok: sadece Android framework sınıfları kullanılıyor.
