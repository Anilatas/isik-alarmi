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
        versionCode = 2
        versionName = "0.2"
    }

    signingConfigs {
        // Her derlemede aynı anahtar: güncellemeler öncekinin üstüne kurulur.
        // Not: depo herkese açık olduğu için bu anahtar gizli değil, sadece kişisel kullanım içindir.
        create("release") {
            storeFile = file("release.p12")
            storeType = "pkcs12"
            storePassword = "isikalarm"
            keyAlias = "isikalarm"
            keyPassword = "isikalarm"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
    lint {
        checkReleaseBuilds = false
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
