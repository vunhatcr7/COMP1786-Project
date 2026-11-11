plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.comp1786.events"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }
    defaultConfig {
        applicationId = "com.example.comp1786.events"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }
    flavorDimensions += "exercise"
    buildFeatures {
        buildConfig = true
        resValues = true
    }
    productFlavors {
        create("basic") {
            dimension = "exercise"
            applicationIdSuffix = ".basic"
            buildConfigField("boolean", "PERSIST_EVENTS", "false")
            buildConfigField("boolean", "ADMIN", "false")
            resValue("string", "app_name", "Event Manager 2")
        }
        create("persistent") {
            dimension = "exercise"
            buildConfigField("boolean", "PERSIST_EVENTS", "true")
            buildConfigField("boolean", "ADMIN", "false")
            resValue("string", "app_name", "Event Manager 3")
        }
        create("admin") {
            dimension = "exercise"
            applicationIdSuffix = ".admin"
            buildConfigField("boolean", "PERSIST_EVENTS", "true")
            buildConfigField("boolean", "ADMIN", "true")
            resValue("string", "app_name", "Event Manager Admin")
        }
    }
}
