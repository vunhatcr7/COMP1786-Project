plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.comp1786.bmi"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "com.example.comp1786.bmi"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
}
