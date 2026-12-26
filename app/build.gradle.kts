plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.para.scorebook"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.para.scorebook"
        minSdk = 23
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }
    // A fixed key keeps the SHA-1 registered with Google the same on every build.
    signingConfigs {
        getByName("debug") {
            storeFile = file("signing.keystore")
            storePassword = "scorebook"
            keyAlias = "scorebook"
            keyPassword = "scorebook"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("com.google.android.gms:play-services-auth:21.5.1")
}
