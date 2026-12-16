plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.nexusbattle"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nexusbattle"
        minSdk = 23
        targetSdk = 35
        versionCode = 12
        versionName = "1.1.1"
    }
}
