plugins { id("com.android.application") }

val keyFile: String? = System.getenv("KEYSTORE_FILE")

android {
    namespace = "com.mathscore.app"
    compileSdk = 36
    defaultConfig {
        applicationId = (System.getenv("APP_ORG")?.takeIf { it.isNotBlank() } ?: "com.mathscore") + ".mathscore"
        minSdk = 24
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull()?.plus(100) ?: 100
        versionName = "6.0"
    }
    signingConfigs {
        if (keyFile != null) create("own") {
            storeFile = file(keyFile!!)
            storePassword = System.getenv("KEYSTORE_PASSWORD")
            keyAlias = "mathscore"
            keyPassword = System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (keyFile != null) "own" else "debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
